# How the WebSocket works, end to end

This walks through one real-time connection from the moment the SPA opens it to the moment a message shows up on someone else's screen, possibly through a different node. The frame tables in the README are the short reference. This document explains the flow behind them.

## The pieces

| Side | File | Job |
|---|---|---|
| SPA | `web/src/core/realtime/chatSocket.ts` | One socket per browser tab: gets a ticket, connects, reconnects with backoff, resubscribes, pings, renews with `AUTH` before the token expires |
| SPA | `web/src/core/realtime/frames.ts` | Frame types (`ClientFrame`, `ServerFrame`) |
| SPA | `web/src/features/rooms/ChatLayout.tsx` | Starts and stops the socket, subscribes to every room in the sidebar, counts unread messages |
| SPA | `web/src/features/rooms/RoomPage.tsx` | Sends messages, shows pending, acked and failed bubbles, merges live frames with history |
| nginx | `web/nginx.conf` (`location = /api/ws`) | Upgrades the connection and sends it to any node (`least_conn`); 1 h read timeout |
| Node | `web/realtime/TicketController` | `POST /api/ws-ticket`: issues a one-time ticket for a valid, unrevoked access token |
| Node | `web/realtime/TicketHandshakeInterceptor` | Redeems the ticket during the HTTP upgrade; no valid ticket, no socket |
| Node | `web/config/RealtimeConfig` | Registers `/ws`, origin check, 16 KB frame limit, 90 s idle timeout, Redis `PSUBSCRIBE chitchat:chat:room:*`, `PSUBSCRIBE chitchat:chat:user:*` and `SUBSCRIBE chitchat:auth:revoked` |
| Node | `web/realtime/ChatWebSocketHandler` | Binds the socket to the ticket's grant, then parses client frames and calls the use cases |
| Node | `web/realtime/ChatSessionRegistry` | This node's open sockets: each one's access grant (user, token `jti`, expiry), its rooms, and indexes from `jti` and from user id to sockets |
| Node | `web/realtime/SocketExpirySweeper` | Every 1 s, closes sockets whose token expired. Every 5 s, closes sockets whose token was revoked (backstop for a missed broadcast) |
| Node | `gateway/realtime/RedisTokenRevocation` | Logout's `SET chitchat:auth:revoked:<jti>` + `PUBLISH chitchat:auth:revoked`, and the lookups |
| Node | `web/realtime/RedisTokenRevokedSubscriber` | Receives revoked `jti`s and closes this node's sockets on them |
| Node | `gateway/realtime/RedisChatPublisher` | `PUBLISH chitchat:chat:room:<roomId>` or `chitchat:chat:user:<userId>` (after the DB commit) |
| Node | `web/realtime/RedisChatSubscriber` | Receives every room and user event from Redis and hands it to the registry (`dispatch` for a room, `dispatchToUser` for a user) |
| Core | `core/realtime/{ticket,redeem,authenticate}`, `core/auth/logout`, `core/room/subscribe`, `core/message/{send,typing,read}`, `core/room/{join,leave,admin,settings,delete,request}` | Auth, membership checks, saving, and building `ChatEvent`s |

A node keeps only **its own open sockets** in memory (see [why not Redis](#why-the-registry-is-in-memory-and-not-in-redis)). Everything shared lives in Redis (tickets, revoked token ids, membership cache, the Pub/Sub broker) and Postgres (messages, members), which is why any node can serve any user.

## 1. Connecting

Browsers can't put an `Authorization` header on a WebSocket, and putting the JWT in the URL would leak it into access logs. So the SPA trades its access token for a short-lived, single-use **ticket** first.

```
SPA                          nginx            node-1                 Redis              node-2
 │ POST /api/ws-ticket         │                 │                      │                   │
 │ Authorization: Bearer …  ──►│────────────────►│ JWT filter: verify   │                   │
 │                             │                 │ EXISTS chitchat:auth:revoked:<jti> ─►│ no │
 │                             │                 │ SET chitchat:ws:ticket:<t> = grant EX 30 │
 │◄── {ticket, expiresIn: 30} ─│◄────────────────│─────────────────────►│                   │
 │                             │                 │                      │                   │
 │ GET /api/ws?ticket=<t>      │                 │                      │                   │
 │ Upgrade: websocket       ──►│── least_conn may pick a different node ─────────────────►│
 │                             │                 │                      │◄── GETDEL ticket ─│ TicketHandshakeInterceptor
 │                             │                 │                      │◄── EXISTS revoked │ Origin in APP_WS_ALLOWED_ORIGINS?
 │◄── 101 Switching Protocols ─│◄─────────────────────────────────────────────────────────│
 │                             │                 │                      │                   │ register socket under jti
 │                             │                 │                      │◄── EXISTS revoked │ (again, after registering)
 │◄── {type: WELCOME, nodeId: "node-2", userId, expiresInSeconds} ─────────────────────────│
```

- The ticket can be issued on one node and redeemed on another, because it lives in Redis.
- `GETDEL` reads and deletes the ticket in one atomic step, so it works exactly once even if two nodes race for it. A missing, used, expired or revoked ticket gets **401** and no socket is ever opened. A foreign `Origin` gets **403**.
- The ticket stores an `AccessGrant`: the principal (`userId`, `username`, `displayName`), the access token's `jti` and its expiry. `/ws-ticket` refuses an expired, unidentified or revoked token, and redeeming refuses a grant that expired or was revoked while the ticket waited.
- `afterConnectionEstablished` registers the socket in `ChatSessionRegistry` under its grant, then checks the revoked list once more. A logout that broadcast between the redeem and the registration found no socket to close, but its Redis key is already set, so this check catches it and closes the socket right after the upgrade.
- From then on every frame on that socket is handled as that user, until the token's expiry (see [Socket auth lifetime](#socket-auth-lifetime)). The SPA shows "Connected to node-N" from `WELCOME.nodeId`.

## 2. Subscribing to rooms

A socket receives nothing until it subscribes. `ChatLayout` subscribes to **every room in the sidebar**, not only the open one, so unread badges keep counting in the background.

```
SPA ── {type: SUBSCRIBE, roomId} ──► node-2: SubscribeRoomUseCase
                                       RoomMembership.requireMember(roomId, userId)
                                         Redis chitchat:room:member:<room>:<user> ? ── hit ──► ok
                                                                                   └─ miss ─► Postgres room_members
                                                                                              (member → cache "1" for 10 min)
                                       registry.subscribe(sessionId, roomId)
SPA ◄── {type: SUBSCRIBED, roomId} ──┘   (not a member → ERROR NOT_FOUND)
```

`ChatSessionRegistry` keeps two maps that mirror each other:

```
roomSessions:  roomId   → {socketId, …}   used to fan out an event to a room
sessionRooms:  socketId → {roomId, …}     used to clean up when the socket closes
```

`chatSocket` also remembers the subscribed room ids in its own `rooms` set. A frame written while the socket is down is dropped, but after every reconnect (`WELCOME`) the client resubscribes to the whole set, so nothing has to be re-requested by hand.

## 3. Sending a message

```
alice (socket on node-2)                Postgres        Redis                        node-1   node-2   node-3
 │ {type: SEND, roomId, content,            │              │                            │        │        │
 │  clientId: "7f3c…"}                      │              │                            │        │        │
 ▼                                          │              │                            │        │        │
node-2  ChatWebSocketHandler → SendMessageUseCase          │                            │        │        │
  1. MessageContent 1–2000 chars, clientId [A-Za-z0-9_-]{1,64}, else ERROR INVALID     │        │        │
  2. requireMember (Redis → Postgres), else ERROR NOT_FOUND│                            │        │        │
  3. INSERT … ON CONFLICT (sender_id, client_id) DO NOTHING ──► committed               │        │        │
     0 rows? → it's a resend: ACK the stored row, skip 4  │                            │        │        │
  4. PUBLISH chitchat:chat:room:<roomId> ─────────────────►│── to every PSUBSCRIBEr ───►│ ──────►│ ──────►│
  5. ACK {clientId: "7f3c…", message} ──► alice           │                            │        │        │
                                                                                         ▼        ▼        ▼
                                                                      RedisChatSubscriber → registry.dispatch(event)
                                                                      roomSessions[roomId] on THIS node → MESSAGE frame
```

Step by step:

1. **Validate.** The content is checked by the domain record `MessageContent`, and the client's id by `ClientMessageId`.
2. **Authorize.** The same membership check as `SUBSCRIBE`. Being subscribed is not enough: someone who left the room can't post through an old subscription.
3. **Store first, once.** The row is saved and committed before anything is broadcast. The id is a ULID, so ids sort by time. `messages` has a unique key on `(sender_id, client_id)`, and the insert is `ON CONFLICT DO NOTHING`. If the row already exists, the client is resending a message the server already has, so the server answers `ACK` with the **stored** message and doesn't publish it a second time.
4. **Publish.** `RedisChatPublisher` sends a `ChatEvent {type: MESSAGE, roomId, message, userId}` as JSON. When a database transaction is open, publishing waits until `afterCommit`, so a node that receives the event can always read the row. A failed publish is only logged, because the message is already safe in Postgres (see [Delivery guarantees](#delivery-guarantees)).
5. **ACK.** Only the sending socket gets `ACK`. It carries the stored message (real id, timestamp and `clientId`).

### What happens on the sending node itself

The sending node does **not** shortcut delivery to its own sockets. Every node, including node-2, is `PSUBSCRIBE`d to `chitchat:chat:room:*`, so Redis sends the event back to node-2 just like it sends it to node-1 and node-3. Each node then does the same thing:

```
dispatch(event):
  subscribers = roomSessions[event.roomId]       ← sockets on THIS node only
  if none → drop (most nodes, most of the time)
  payload = serialize once
  for each socket → send MESSAGE (through ConcurrentWebSocketSessionDecorator)
```

There is one code path for "same node" and "other node", so they can't drift apart. Alice gets her own message as a `MESSAGE` too, which is how her **other tabs** (possibly on other nodes) see it. The cost is one extra hop through Redis, about a millisecond on the same host.

`ConcurrentWebSocketSessionDecorator` serializes concurrent writes to a socket, because Redis events and direct replies can arrive on different threads. It also protects the node from a slow client: if a send blocks for more than 10 s, or more than 512 KB piles up unsent, that socket is closed instead of slowing down everyone else. The client then reconnects and catches up.

### Member events

`POST /rooms/join` and `POST /rooms/{id}/leave` publish `MEMBER_JOINED {member, message}` and `MEMBER_LEFT {userId, message}` on the same room channel, through the same `dispatch`. `message` is a stored notice (see [section 6](#6-member-notices-typing-and-read-receipts)). On `MEMBER_LEFT`, each node also unsubscribes **that user's own sockets** from the room after sending them the frame. The leaver stops receiving the room immediately, and their open pages navigate away.

### Room moderation events

Some events concern everyone in a room, others only one person. They use different channels:

| Event | Channel | Who gets it |
|---|---|---|
| `MEMBER_ROLE_CHANGED {userId, member}` | `chitchat:chat:room:<roomId>` | every socket subscribed to the room |
| `ROOM_UPDATED {joinApproval}` | `chitchat:chat:room:<roomId>` | every socket subscribed to the room |
| `ROOM_DELETED` | `chitchat:chat:room:<roomId>` | every socket subscribed to the room; each node then unsubscribes them all |
| `JOIN_REQUESTED`, `JOIN_REQUEST_CLOSED {request}` | `chitchat:chat:user:<adminId>`, once per admin | every socket of each super admin and admin |
| `JOIN_APPROVED`, `JOIN_REJECTED {request}` | `chitchat:chat:user:<requesterId>` | every socket of the requester |

A requester isn't a member yet, so they can't `SUBSCRIBE` to the room. That is why request events go to the user channel. `ChatSessionRegistry.dispatchToUser` finds the user's sockets on this node through its `userSessions` index, whatever rooms they watch. The join-request events are sent to the room's admins one by one instead of to the room channel, because plain members must not see who asked to join.

```
dave (node-1)             node-2 (POST /join)                 Redis                  bob, admin (node-3)
   │── POST /rooms/join ────────►│ insert join_requests (pending)    │                          │
   │◄── {status: PENDING} ───────│ PUBLISH chat:user:<bob> ─────────►│── JOIN_REQUESTED ───────►│
   │                             │                                   │       POST …/approve ◄───│
   │                             │                                   │◄── PUBLISH chat:user:<dave>, room MEMBER_JOINED
   │◄── JOIN_APPROVED ───────────┼───────────────────────────────────│── JOIN_REQUEST_CLOSED ──►│ (and every other admin)
   │ SUBSCRIBE roomId (now a member)
```

Approving and rejecting both start by deleting the `join_requests` row, and only the admin whose delete removed it goes on. Two admins clicking at once therefore can't add the member twice; the second gets 404. Admin rights are read from `room_members.role` in Postgres on every call, so removing an admin takes effect at once.

Deleting a room sets `rooms.deleted_at`. Every room query skips such rooms, so `SUBSCRIBE`, `SEND`, history and the invite link answer `NOT_FOUND` from then on. The cached membership of each member is cleared after the commit, so no node keeps letting someone into a room that is gone.

## 4. How the client shows a message

The server stores only the message row (with the sender's `clientId`). `SEND`, `ACK` and `MESSAGE` are not stored anywhere: they are the request, the reply, and the broadcast for that one row. The client holds the visible list in React state (`RoomPage`'s `messages`) and builds it from three sources:

| Source | When | Effect on the list |
|---|---|---|
| History `GET /rooms/{id}/messages` | Room opened, every `WELCOME` (reconnect), scrolling near the top | Merge by `id`; confirms pending bubbles by `clientId` |
| Your own `SEND` | You press Enter | Add an **optimistic** bubble right away and put it in the **outbox** |
| `ACK` / `MESSAGE` / `ERROR` frames | Server replies or broadcasts | Confirm, merge, or mark as failed |

### The life of one bubble

```
press Enter
  clientId = crypto.randomUUID()
  outbox[clientId] = content
  chatSocket.send(roomId, content, clientId)
  add {id: "pending-<clientId>", clientId, pending: true, queued: !written}
        written     → "Sending…"
        not written → "Waiting for connection…" (socket is down; it stays in the outbox)

  ├─ ACK / MESSAGE / history row with this clientId
  │     → delete from outbox, drop the pending bubble, merge the real message → normal bubble with time
  ├─ ERROR {clientId}
  │     → delete from outbox, keep the bubble, show the error in red with a "Retry" link
  │       (Retry puts it back in the outbox and sends it again with the SAME clientId)
  └─ socket drops before any of the above
        → bubble keeps waiting; on the next WELCOME:
            1. reload the latest history page → if the server had saved it, the row (with clientId) confirms it
            2. flush the outbox: resend whatever is still unconfirmed, with the same clientIds
               → the server stores the new ones, and ACKs the stored row for any it already had
```

**`clientId` is the client's name for a message before the server has given it a real id.** The client invents it, and the server stores it with the row and returns it in every `ACK`, `MESSAGE` and history row. It does two jobs:

- **Correlation:** when an `ACK`, `MESSAGE` or `ERROR` arrives, the client knows which pending bubble it belongs to.
- **Idempotency:** resending a message with the same `clientId` never creates a second row. That makes it safe for the client to resend everything it isn't sure about after a reconnect, which is what closes the "sent but never acknowledged" gap.

**No duplicates.** The sender can see the same row up to three times (`ACK`, `MESSAGE`, history), in any order. `mergeMessages` keys confirmed messages by their real id and removes any pending bubble whose `clientId` came back, so whichever arrives first wins and the rest are no-ops.

**Ordering.** Confirmed messages are sorted by id. ULIDs sort by creation time, so live frames, history pages and reconnect reloads interleave correctly no matter which arrived first. Pending bubbles always sort after confirmed ones, in the order you typed them.

**Other screens.**
- `ChatLayout` listens to the same frames. It increments the unread badge for a `MESSAGE` in a room that isn't open and wasn't sent by you, and clears it when you open the room.
- Members: `MEMBER_JOINED` adds or replaces the member in the open room's member list and merges its notice. `MEMBER_LEFT` removes them and merges its notice, or navigates away if it was you.

### Paging back through history

Opening a room loads the latest page (`limit=50`). `RoomPage` then loads older pages on its own:

```
onScroll: scrollTop < 150 px and hasMore and not already loading
  → GET /rooms/{id}/messages?before=<oldest confirmed id>&limit=50
  → remember {scrollHeight, scrollTop}, merge the page, then in a layout effect:
        scrollTop = newScrollHeight − oldScrollHeight + oldScrollTop     (the view doesn't jump)
  → hasMore = page.hasMore; at the start the list shows "This is the start of the conversation"
```

If the first page doesn't fill the viewport, there's nothing to scroll, so the page keeps loading older pages until it does or `hasMore` is false. The server pages by id (`id < before order by id desc limit n+1`), which is stable while new messages arrive, and the extra row tells it whether there is more.

## 5. Keeping the connection alive and catching up

| Mechanism | Value | Why |
|---|---|---|
| Client `PING` → server `PONG` | every 25 s | Keeps the socket from looking idle to the server and nginx |
| Server idle timeout | 90 s | Drops dead clients that stopped pinging |
| nginx `proxy_read_timeout` | 1 h | Upper bound for one proxied connection |
| Renew with `AUTH` | 30 s before the access token expires | Keeps the socket past its token's expiry without reconnecting ([details](#socket-auth-lifetime)) |
| Reconnect backoff | 0.5 s × 2ⁿ, max 15 s, plus up to 0.5 s jitter | Spreads out reconnect storms when a node dies |

When the socket closes for any reason (node stopped, network blip, slow-client kick, access token expired or revoked), `chatSocket` does this:

```
close → status "connecting" → wait (backoff) → POST /ws-ticket (a fresh ticket; access token refreshed on a 401)
      → new WebSocket (nginx may pick any healthy node) → WELCOME
      → resubscribe every remembered room → RoomPage reloads the latest history page and merges by id
      → RoomPage reloads the member list (read cursors) and resends its outbox (same clientIds)
```

The reload closes the receive gap: anything broadcast while this client was disconnected is already in Postgres, so it comes back with the history page. The outbox closes the send gap: anything you sent that the server never confirmed is sent again, and the unique `(sender_id, client_id)` key makes that safe.

## 6. Member notices, typing and read receipts

All three ride the same room channel and the same `dispatch` as messages. They differ in what is stored.

| Feature | Client sends | Stored | Broadcast |
|---|---|---|---|
| Join / leave notice | (REST join / leave) | a `messages` row with `kind` `JOINED` / `LEFT` | inside `MEMBER_JOINED` / `MEMBER_LEFT` |
| Typing | `TYPING {roomId}` | nothing | `TYPING {roomId, userId}` |
| Read receipt | `READ {roomId, messageId}` | `room_members.last_read_message_id` | `READ {roomId, userId, messageId}`, only when the cursor moved |

**Join and leave notices.** The join or leave and its notice are written in one transaction, and the event is published after commit. The notice is an ordinary message row: its sender is the member who joined or left, its `content` is empty and its `clientId` is its own id. That's why it appears in history, pages like any other message, and counts toward read cursors. The SPA renders it as a centered "Alice joined the room · 10:32" line and doesn't count it as unread.

**Typing.** While the draft is not empty, the SPA sends `TYPING` at most once every 3 s. Receivers keep `typingUntil[userId] = now + 5 s` and show "Alice is typing…", "Alice and Bob are typing…" or "Several people are typing…" under the list. An entry disappears when it expires, when that member's message arrives, or when they leave. The server checks membership (Redis-cached) and publishes. Nothing is stored, so a lost `TYPING` only means the indicator shows a bit later.

**Read receipts.** Each member has one read cursor per room, the id of the newest message they have seen. ULIDs sort by time, so "has Bob read message M?" is `bob.lastReadMessageId >= M.id`, with no row per message per reader.

```
RoomPage (tab visible AND scrolled to the bottom)
  latest = newest confirmed message id
  if latest > last id this page reported → READ {roomId, messageId: latest}
        │
node    ▼  requireMember → message must exist in that room (else NOT_FOUND)
        UPDATE room_members SET last_read_message_id = :id
         WHERE room_id = :room AND user_id = :me
           AND (last_read_message_id IS NULL OR last_read_message_id < :id)
        1 row → PUBLISH READ {roomId, userId, messageId}       0 rows → nothing (older or repeated)
        │
every   ▼  RoomPage: members[userId].lastReadMessageId = max(current, messageId)
```

The page reports again when new messages arrive while you are at the bottom, when you scroll back down, and when the tab becomes visible or focused. The cursor only moves forward, so out-of-order or repeated `READ`s are harmless.

How your own messages show it (others = every member except you):

| State | Meta line |
|---|---|
| Not stored yet | "Sending…" / "Waiting for connection…" |
| Stored, no one has read it | `10:32 ✓` |
| Read by some | `10:32 ✓✓` (hover lists who) |
| Read by every other member | `10:32 ✓✓`, highlighted |
| Your latest message, read by anyone | adds "· Seen by Alice and Bob" (or "Seen by everyone") |

Read cursors arrive with `GET /rooms/{id}` (`members[].lastReadMessageId`) and are refreshed on every `WELCOME`, so a `READ` missed during a disconnect is corrected on the reconnect.

## Delivery guarantees

- **Saved before published, always.** A message that got an `ACK` is in Postgres.
- **Stored exactly once per `clientId`.** Resends (automatic after a reconnect, or "Retry") never create a duplicate row.
- **Live delivery is at most once.** Redis Pub/Sub doesn't buffer. A node that is down, or briefly disconnected from Redis, misses events published in that window. A failed `PUBLISH` is logged and not retried.
- **Typing and read events are best effort.** They are at most once like everything else on Pub/Sub. Typing isn't stored at all, and a read cursor is stored, so it is right again after the next reload.
- **Eventually complete.** Every (re)connect reloads the latest 50 messages, so a client that missed a broadcast sees it at its next reconnect. A client that stays connected while a broadcast is lost (for example, Redis restarted while the socket stayed up) won't see that message until it reconnects or reopens the room.
- **Per-room order.** Redis delivers a channel's messages to each subscriber in publish order. Two nodes publishing to the same room at the same moment may still interleave out of id order, and the client's sort by id fixes that.

## Why the registry is in memory, and not in Redis

`ChatSessionRegistry` keeps its maps in `ConcurrentHashMap`s inside each node's JVM. That is deliberate:

- **The values are live TCP connections.** A `WebSocketSession` wraps an open socket owned by this process's Tomcat. It can't be serialized into Redis, and if node-1 read "socket X" out of Redis it still couldn't write a byte to it, because the connection terminates in node-2's process. Only the node that holds a socket can send on it, so the "which socket do I write to" lookup must be local.
- **Redis already plays the shared role.** What has to cross nodes is the *event*, and that is what Pub/Sub carries. Each node then answers locally: "which of *my* sockets care?" That's an in-memory lookup per event, with no network round trip on the hot path.
- **Nothing is lost when a node dies.** Its sockets die with it, so its registry entries would be wrong anyway. Clients reconnect to another node and rebuild their entries there by resubscribing. A copy in Redis would just be stale data to clean up.
- **Why `ConcurrentHashMap`:** the maps are touched by many threads at once. Tomcat threads handle `SUBSCRIBE`/close, and the Redis listener thread runs `dispatch`. `ConcurrentHashMap` (and its key sets) gives lock-free reads and safe concurrent updates, and `computeIfPresent` removes an empty room set atomically.

What *could* go into Redis is a summary such as "node-2 has subscribers for room R" or "user U is online". That's the basis of the [per-room subscription](#a-subscribe-per-room-only-where-needed) optimization and of a presence feature. The socket handles themselves stay local.

## Why every node gets every event, and how to scale past it

Today each node runs one pattern subscription, `PSUBSCRIBE chitchat:chat:room:*`. Redis therefore sends **every event of every room to every node**, and each node throws away the events for rooms none of its sockets watch (`roomSessions[roomId]` is empty).

```
1 message → 1 PUBLISH → N copies (one per node), whether a node needs it or not
total Redis → node traffic = (messages/sec across all rooms) × N
```

With 3 nodes that is nothing. The cost grows with *nodes × total traffic*: at 30 nodes, each node receives and parses the whole cluster's chat traffic just to discard roughly 29/30 of it. There are three ways to fix that, in increasing effort.

### a) Subscribe per room (only where needed)

A node subscribes to `chitchat:chat:room:<id>` (an exact `SUBSCRIBE`, no pattern) when its **first** local socket subscribes to that room, and unsubscribes when its **last** one leaves:

```
registry.subscribe(session, room):   if roomSessions[room] was empty → container.addMessageListener(ChannelTopic(room))
registry.unsubscribe/unregister:     if roomSessions[room] became empty → container.removeMessageListener(...)
```

Redis then sends each event only to nodes that have someone in the room. Things to handle:
- **Subscription latency:** the Redis `SUBSCRIBE` must complete before replying `SUBSCRIBED`, otherwise the first messages can slip past. The history reload on `WELCOME` already covers the gap.
- **Churn:** users flipping between rooms cause many `SUBSCRIBE`/`UNSUBSCRIBE` calls. Delaying the unsubscribe by a few seconds avoids flapping.
- **Many channels:** one channel per active room per node. Redis handles hundreds of thousands, but it is more state to watch.

### b) Shard rooms into a fixed set of channels

Hash each room onto one of K channels, `chitchat:chat:shard:<hash(roomId) % K>` (for example K = 64). Publish to the room's shard, and have nodes subscribe only to the shards their sockets need (or, with a smarter load balancer, route users of a shard to the same nodes). The number of channels is fixed and small, and churn drops because a shard stays subscribed while any of its rooms is active. The trade-off is some over-delivery: a node gets the whole shard, not just its rooms.

### c) Redis Cluster with sharded Pub/Sub

Plain `PUBLISH` in a Redis **Cluster** is broadcast to *every* cluster node over the cluster bus, so adding Redis nodes doesn't add Pub/Sub capacity. Redis 7+ has **sharded Pub/Sub** (`SPUBLISH` / `SSUBSCRIBE`): a channel lives on the shard that owns its hash slot and stays on that shard. Combined with (a) or (b), Pub/Sub then scales with the Redis cluster. Spring Data Redis supports it through the cluster connection.

Beyond that, if live delivery must not lose messages, swap Pub/Sub for a log the nodes read (Redis Streams with consumer offsets, or Kafka) so a node that blinks can resume where it stopped instead of relying on the history reload.

## Socket auth lifetime

**A socket lives as long as the access token behind it**, unless the client hands it a fresher one or the token is revoked. No session id is involved: the JWT's own `exp` is the clock and its `jti` is the handle for revoking it.

```
SPA (chatSocket)                                 node (any)
  POST /ws-ticket (Bearer, jti J, exp = T) ───►  ticket → {principal, J, T}
  connect ?ticket= ───────────────────────────►  grants[socket] = {user, J, T}, tokenSessions[J] += socket
  ◄── WELCOME {expiresInSeconds: T − now}
  timer at (T − 30 s):
    POST /auth/refresh → new access token (jti J', exp = T')
    {type: AUTH, accessToken} ─────────────────►  verify JWT, not revoked
                                                  same userId as the socket? else ERROR FORBIDDEN
                                                  grants[socket] = {J', T'}, moved from J to J' in the index
  ◄── AUTHED {expiresInSeconds: T' − now}         (timer re-armed for T' − 30 s)

  no AUTH before T (tab asleep, refresh failed):
                                                  inbound frame after T → close 4401
                                                  outbound event after T → close 4401 instead of sending
                                                  SocketExpirySweeper (every 1 s) → close 4401
  ◄── close 4401 "Access token expired"
  reconnect: POST /ws-ticket → 401 → refresh
       refresh ok → new ticket → new socket → WELCOME (history reload as usual)
       refresh 401 → session-expired event → login page
```

Why 30 s before expiry: `/auth/refresh` hands back the cached access token while it has more than 45 s left. At 30 s left the cache has moved on, so the refresh returns a genuinely new token.

### Logout closes the login's sockets

```
tab A: POST /auth/logout (refresh cookie, Bearer = tab A's token)
node-1: cached access token of this login (chitchat:session:access:<refresh hash>) → jti J
        tab A's bearer token → jti J (usually the same token; revoked too if it differs)
        delete the refresh session (Postgres + cache)
        SET chitchat:auth:revoked:J 1 EX <seconds until J's exp>
        PUBLISH chitchat:auth:revoked J
every node: tokenSessions[J] → close 4401 "Access token revoked"
tab B (same browser, socket on node-3): closed → refresh → no cookie → 401 → login page
```

- **Tabs of one browser share a token.** Refresh returns the cached token, so they all hold `J` and all close.
- **Other devices are separate logins** with their own tokens, so they stay connected.
- **A stolen copy of `J`** is closed too, and can't open a new socket: `/ws-ticket` refuses it, and so does the handshake for a ticket issued before the logout.
- **A missed broadcast** (a node reconnecting to Redis at that moment) is caught by the sweeper's 5 s check, which reads the revoked keys of all its sockets' `jti`s in one `MGET`.
- **The revoked key expires with the token**, so the list never grows past the tokens that are still alive.

### What logout can't find

Logout knows two tokens: the one cached for the login, and the bearer of the tab that logs out. A tab holding an **older** token isn't closed until that token expires. It happens in two ways:

1. **The cache rolled over.** The cached token is dropped 45 s before it expires, so a tab can be on the previous token for at most those 45 s. That tab also renews within 30 s, so this gap is negligible.
2. **The refresh token rotated.** Refresh tokens rotate in their last 7 days (`APP_TOKEN_ROTATION_BEFORE_EXPIRE`), and rotation starts a new cache entry. An example, with 15-minute access tokens:

```
day 24, 10:00  tab A and tab B are open, both on access token T1 (jti J1, exp 10:15)
               cached under refresh token R1
10:05          tab A reloads → POST /auth/refresh with R1 → rotation is due
               new refresh token R2 (cookie updated for the whole browser)
               new access token T2 (jti J2), cached under R2; R1's cache entry is dropped
               tab A connects with T2. tab B's socket is still on T1 and only renews at 10:14:30
10:06          tab A logs out: cookie R2 → cached T2 → revoke J2; bearer T2 → J2 again
               nothing points at J1 any more → tab B's socket stays open (and T1 could still get tickets)
10:14:30       tab B tries to renew: refresh with R2 → session deleted → 401 → login page
               (at the latest its socket closes at 10:15, when T1 expires)
```

So in the rare case a login's refresh token rotated while one tab kept an older socket open, that one socket lives up to one more access-token lifetime (≤ 15 min). Closing it too would mean keeping a small set of each login's live `jti`s in Redis and carrying it across rotations.

### What this gives

- **Logout closes every socket of that login at once**, on every node, without a session id in the JWT and with no per-frame lookups: frames are checked against the in-memory grant, and Redis is read only when issuing and redeeming a ticket, on `AUTH`, and by the 5 s sweep.
- **No disruption for a normal tab.** Renewal happens on the open socket, with no reconnect and no history reload. If a renewal is missed (laptop asleep), the socket closes with `4401` and the normal reconnect path takes over.
- `AUTH` only accepts a token of the same user. Room membership is still checked live on `SEND`, `SUBSCRIBE`, `TYPING` and `READ`, and `MEMBER_LEFT` unsubscribes the leaver's sockets on every node.

Not covered: REST. `JwtAuthenticationFilter` doesn't read the revoked list, so a revoked token keeps working for HTTP calls until it expires. Checking `chitchat:auth:revoked:<jti>` there would close that, at one Redis `EXISTS` per request. There is also no "log out everywhere"; that would need a per-user cutoff time instead (reject tokens issued before it).

## Failure cases at a glance

| What happens | What the user sees | Why it recovers |
|---|---|---|
| The node holding the socket dies | "Connecting…" for a few seconds, then connected to another node | nginx `max_fails` skips the dead node, the client reconnects, resubscribes and reloads history |
| Another node dies | Nothing | Events still reach the surviving nodes through Redis |
| Redis restarts | Sends fail with `SERVER_ERROR` while it's down. Live events during the restart are lost | Spring reconnects the listener. Missed messages show up at the next reconnect or room open |
| Postgres down | `SEND` returns `ERROR SERVER_ERROR` and the bubble shows the error | Nothing is published without a saved row |
| Ticket expired, reused or revoked | Handshake returns 401 and the client retries with a new ticket | Backoff loop |
| Access token expired without `AUTH` | Socket closes with `4401` | Reconnect with a fresh ticket, or the login page if the refresh fails |
| Logout in another tab of the same browser | Socket closes with `4401` "Access token revoked" | Refresh fails (no cookie), login page |
| A node misses the revocation broadcast | Its socket on the revoked token stays open for up to 5 s more | The sweeper's revoked-key check |
| Client too slow to read | Its socket is closed by the decorator | Reconnect and history reload |
| Malformed frame | `ERROR BAD_FRAME` | Socket stays open |
| Connection drops after `SEND`, before `ACK` | Bubble shows "Sending…" until the reconnect, then the real message | History confirms it by `clientId`, or the outbox resends it and the server dedupes |
| Sending while offline | Bubble shows "Waiting for connection…" | Outbox sends it on the next `WELCOME` |

## Known gaps

- The outbox lives in the open room's page. Navigating to another room or reloading the tab before a pending message is confirmed drops the unconfirmed bubble. If the server had saved it, it shows up from history. If it never reached the server, it is gone. A per-tab outbox in `chatSocket` (or in `sessionStorage`) would keep it across navigation.
- `UNSUBSCRIBE` and `SUBSCRIBE` written while disconnected aren't queued. They are replayed from the remembered room set on the next `WELCOME`, which has the same effect.
- No presence (online / offline). It would be an ephemeral event on the same room channels, plus a per-user TTL key in Redis.
- Read cursors drive the ticks but not the sidebar's unread badges. Those are still counted in the browser from live `MESSAGE` frames, so they start at zero after a reload.
