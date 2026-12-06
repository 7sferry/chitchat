# Chitchat

A group chat app: users register, log in, create rooms, share an invite link, and chat in real time. The backend runs as **3 identical nodes** behind nginx; a user connected to node-1 chats live with a user on node-3.

| Layer | Tech |
|---|---|
| Frontend | Vite + React 19 + TypeScript, react-router |
| Backend | Java 25, Spring Boot 4.2 (Web MVC, WebSocket, Security, Data JPA, Flyway) |
| Realtime | Raw WebSocket (`/api/ws`), fanned out across nodes over **Redis Pub/Sub** |
| Cache | Redis: sessions, access tokens, room membership, WebSocket tickets, revoked access-token ids |
| Database | PostgreSQL 16 (schema managed by Flyway) |
| Gateway | nginx: serves the SPA, load-balances `/api` (`least_conn`) and WebSockets |
| Auth | Ed25519-signed JWT access token (memory only) + rotating opaque refresh token (httpOnly cookie) |

## Architecture

```
                         Browser (React SPA)
                 access token in JS memory, refresh token in httpOnly cookie
                                   │  http://localhost:8200
                                   ▼
                    ┌──────────── nginx gateway ────────────┐
                    │  /          → static SPA (dist)        │
                    │  /api/*     → least_conn upstream      │
                    │  /api/ws    → same upstream, upgraded  │
                    └──────┬──────────────┬──────────────┬───┘
                           ▼              ▼              ▼
                       app1:8280      app2:8280      app3:8280      (identical, stateless
                       node-1         node-2         node-3          except open sockets)
                           │              │              │
                           └──────────────┼──────────────┘
                     every node talks to BOTH stores (nothing is pinned to a node)
                         ┌────────────────┴─────────────────┐
                         ▼                                  ▼
                  ┌──────────────┐              ┌──────────────────────────────────┐
                  │  PostgreSQL  │              │ Redis                            │
                  │ users, rooms,│              │ cache: sessions, members, revoked│
                  │ members, msgs│              │ broker: PUBLISH / PSUBSCRIBE     │
                  └──────────────┘              │   chitchat:chat:room:*           │
                                                │   chitchat:auth:revoked          │
                                                └──────────────────────────────────┘
           your existing `postgres` and `redis` containers, reached via host.docker.internal
```

No node keeps anything another node needs. Every request can land on any node, with no sticky sessions:

- **Users, rooms, members, messages** live in Postgres.
- **Refresh sessions** live in Postgres (hashed) and are cached in Redis, so a token issued by node-1 refreshes on node-3 and a logout on node-2 revokes it everywhere.
- **WebSocket tickets** live in Redis, so a ticket from node-1 opens a socket on node-2.
- **Revoked access tokens** are listed in Redis and broadcast on `chitchat:auth:revoked`, so a logout on node-1 closes that login's sockets on node-2 and node-3.
- **Live messages**: the node that receives a `SEND` saves the message to Postgres, then `PUBLISH`es it to `chitchat:chat:room:<roomId>`. Every node `PSUBSCRIBE`s to `chitchat:chat:room:*` and pushes the event to its own sockets that subscribed to that room.
- **Events for one user** (join request approved or rejected, a new request for a room's admins) go to `chitchat:chat:user:<userId>`. Every node `PSUBSCRIBE`s to `chitchat:chat:user:*` and pushes them to that user's sockets, whether or not they subscribed to a room.

### Message flow across nodes

```
alice (socket on node-2)                                   bob (socket on node-3)
   │ SEND {roomId, content, clientId}                            │
   ▼                                                             │
 node-2: check membership (Redis cache → Postgres)               │
         INSERT message (Postgres)                               │
         PUBLISH chitchat:chat:room:<id>  ──► Redis ──► node-1, node-2, node-3
         ACK {clientId, message} → alice                         │
                                     node-3: local subscribers of <id> ──► MESSAGE → bob
```

The sending node gets its own event back from Redis like every other node, so local and remote sockets go through the same delivery path. The full walkthrough (ticket handshake, subscriptions, `clientId` and `ACK`, how the UI merges frames, reconnects, scaling options) is in [docs/websocket.md](docs/websocket.md).

Redis Pub/Sub delivers at most once. A message is always saved before it is published, and on every (re)connect the client reloads the latest page of history and merges by message id. A dropped broadcast is therefore filled in the next time the client reconnects.

## Chat features

- **Joining**: open an invite link, or paste the link or just its code into **Invite link or code** in the sidebar.
- **Roles**: the creator of a room is its **super admin**. Only the super admin can make a member an admin or remove an admin, turn join approval on or off, and delete the room. The super admin can't leave the room or lose the role. **Admins** can approve or reject join requests and see and renew the invite link. Members see the role tags in the member list, and a role change shows live everywhere.
- **Join approval**: a per-room switch (**Approve joins** in the room header, off by default). When it is on, using the invite link creates a join request instead of a membership. The room's admins get the request live and approve or reject it. The requester sees it under **Waiting for approval** in the sidebar, and the room appears for them as soon as it is approved. A request can only be resolved once; when two admins click at the same time, the second gets 404. When approval is off, links join right away as before.
- **Deleting a room**: the super admin's **Delete room** soft-deletes it (`rooms.deleted_at`). The room leaves everyone's list live. Its history, invite link and join requests stop working, and sending into it is refused. The rows stay in Postgres.
- **Join and leave notices**: joining through an invite link or leaving a room writes a `JOINED` / `LEFT` message into the room, so "Alice joined the room" shows live and stays in the history.
- **History paging**: opening a room loads the latest 50 messages. Scrolling near the top loads the 50 before the oldest one shown, keeping the scroll position, until the start of the conversation.
- **Typing**: while you type, the SPA sends `TYPING` at most every 3 s. Others see "Alice is typing…" for 5 s after the last one, or until her message arrives. Nothing is stored.
- **Sent and read**: your own messages show `✓` once stored. Each member has a read cursor (the newest message id they have seen, stored in `room_members.last_read_message_id`). It only moves forward, and every change is broadcast as `READ`. A message shows `✓✓` once someone has read it, highlighted when every other member has, and your latest message says who has seen it. The SPA reports a read only while the tab is visible and scrolled to the bottom.

## Auth (mirrors qlaundry)

| Token | Where it lives | Lifetime |
|---|---|---|
| Access token: JWT, Ed25519, claims `jti` (random id), `sub` (username), `userId`, `displayName` | JS module variable only; gone on reload | 15 min |
| Refresh token: 32 random bytes | `refresh_token` cookie, `HttpOnly`, `SameSite=Lax`, `Path=/api/auth`; DB stores only its SHA-256 | 30 days |

- **Login** `POST /api/auth/login` returns `{accessToken}` and sets the cookie. The response body never contains the refresh token.
- **Reload**: the SPA calls `POST /api/auth/refresh` (cookie only) to get a new access token.
- **Refresh** reuses a cached access token while it has more than 45 s left. Within 7 days of expiry it **rotates**: it issues a new refresh token and cookie, and the old one keeps working for a 60 s grace period. Concurrent refreshes on different nodes are coordinated in Redis: the first takes a `SET NX` rotation lock, the others get an access token without rotating, and a replay within the grace window gets the same rotated pair.
- **Frontend**: a single-flight refresh shared by concurrent requests, one retry after a 401, and a session-expired event that logs the user out (`web/src/core/auth`, `web/src/core/http/httpClient.ts`).
- **WebSocket auth**: browsers can't set headers on a WebSocket, so the SPA first calls `POST /api/ws-ticket` (Bearer) to get a one-time ticket. The ticket holds the access token's grant (user, `jti`, expiry) in Redis for 30 s and is consumed with `GETDEL` when the SPA connects to `/api/ws?ticket=…`. A missing, used, expired or revoked ticket gets 401 and no socket is ever opened. The handshake also checks `Origin` against `APP_WS_ALLOWED_ORIGINS`. The access token never appears in a URL.
- **Sockets expire with their access token**: the node closes a socket with `4401` once its token's `exp` passes. 30 s before that, the SPA refreshes its access token and sends it as `AUTH` on the open socket, which moves the socket to the new token with no reconnect.
- **Logout closes the login's sockets at once**: logout revokes the login's current access token (cached in Redis under the refresh token) and the bearer token of the tab that logs out. Revoking means `SET chitchat:auth:revoked:<jti>` for the token's remaining lifetime and `PUBLISH chitchat:auth:revoked <jti>`. Every node closes its sockets on that `jti` with `4401`, and `/ws-ticket`, the handshake and `AUTH` all refuse a revoked token. The JWT carries no session id, only its own `jti`. REST does not check the list, so it keeps accepting the revoked token until it expires (≤ 15 min).
- **Authorization**: room membership. Non-members get **404** (not 403) for anything about a room, so room ids can't be probed. Only the owner sees and regenerates the invite code; the owner can't leave their own room.

## Building and running the 3 nodes

### Prerequisites

- Docker Desktop with Compose v2
- JDK 25 (to build the jar), or run the build inside any JDK 25 container
- [Bun](https://bun.sh) 1.x (to build the SPA); `npm` works too
- Your **existing Postgres and Redis containers**, published on the host as `localhost:5432` (user `postgres`, password `12345`) and `localhost:6379` (password `12345`). Compose does not start its own; the nodes reach yours through `host.docker.internal`.

The gateway image is `nginx:alpine` and the app image is `eclipse-temurin:25-jre`. The jar and the SPA are built on the host and copied in, so no JDK or Node image is needed.

Create the database once:

```bash
docker exec postgres psql -U postgres -c "create database chitchat"
```

Flyway creates the tables when the first node starts. All Redis keys and Pub/Sub channels are prefixed with `chitchat:`, so chitchat can share a Redis with other apps (Pub/Sub channels ignore the Redis DB index, so a separate DB number alone wouldn't isolate them).

### 1. Build the artifacts

```bash
./mvnw -B package                      # backend jar → target/chitchat-0.0.1-SNAPSHOT.jar (runs unit tests)
cd web && bun install && bun run build # SPA → web/dist
cd ..
```

On Windows PowerShell use `.\mvnw.cmd -B package`.

### 2. Start the cluster

```bash
docker compose up -d --build
docker compose ps                      # wait until app1..app3 show (healthy); first start takes ~1 min
```

| Service | Host port | Purpose |
|---|---|---|
| `gateway` | **8200** | Open http://localhost:8200. SPA + load-balanced API/WebSocket |
| `app1` / `app2` / `app3` | 8201 / 8202 / 8203 | Each node directly (debugging, smoke test) |

Every host port uses the 82xx range, and inside the containers each node listens on 8280. To point at a different Postgres or Redis, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT` and `REDIS_PASSWORD` before `docker compose up`, either in the shell or in a `.env` file next to `docker-compose.yml`.

The three nodes run the same image and differ only in `APP_NODE_ID`. Flyway migrations are safe when all three start at once, because Flyway takes a Postgres advisory lock and only one node migrates.

### 3. Check that it works across nodes

**Automated**: registers users, creates and joins a room, opens sockets on different nodes, sends both ways, resends a message to check it isn't stored twice, checks join and leave notices, typing and read receipts across nodes, checks history and paging, checks that only the super admin appoints and removes admins, toggles join approval and deletes the room, that an admin on another node approves or rejects a join request and both sides are told live, and that a deleted room disappears everywhere, refreshes on a different node than the login, checks that a socket needs a valid, unused ticket, renews a socket in place with `AUTH` (and refuses another user's or an invalid token), and checks that logout closes that login's sockets on other nodes and refuses its tickets while another device stays connected:

```bash
node scripts/cross-node-check.mjs                            # talks to 8201/8202/8203 directly
NODES=http://localhost:8200 node scripts/cross-node-check.mjs  # the same, through nginx
```

**By hand**:

1. Open http://localhost:8200 in a normal window and register `alice`. Create a room and click **Copy invite**.
2. Open a private/incognito window (separate cookie jar), register `bob`, and paste the invite link, then click **Join room**.
3. The sidebar shows **Connected to node-N** for each user. Reload until they differ (nginx uses `least_conn`), then chat. Messages appear instantly on both sides.
4. Each API response carries an `X-Chitchat-Node` header, and the nginx access log shows `node=` per request: `docker compose logs -f gateway`.

**Failover**: `docker compose stop app2`. Clients on node-2 show *Connecting…*, reconnect through nginx to another node within a few seconds, reload any history they missed, and carry on. `docker compose start app2` brings it back.

### Rebuilding after changes

```bash
./mvnw -B package -DskipTests && docker compose up -d --build app1 app2 app3
cd web && bun run build && cd .. && docker compose up -d --build gateway
```

### Stopping

```bash
docker compose down        # stops the 3 nodes and the gateway; your Postgres and Redis keep running and keep the data
```

## Running the nodes on 3 separate machines

The compose file runs everything on one host. To spread it across machines, keep exactly one Postgres and one Redis that **every** node can reach, and run the same app image on each machine. Where the databases live doesn't matter to the nodes. For example, with a fourth machine for the shared services:

```
machine D: postgres, redis, gateway (nginx)      ← shared by all nodes
machine A: app (node-1) ─┐
machine B: app (node-2) ─┼─► all point DB_URL / REDIS_HOST at machine D
machine C: app (node-3) ─┘
```

With only three machines you can put the shared services on one of them (say machine A, next to node-1). Node-1 still has no special role: it reaches them over the network like node-2 and node-3.

1. Build `chitchat-app:latest` once and push it to a registry, or `docker save` / `docker load` it on each machine.
2. On every app machine:
   ```bash
   docker run -d --name chitchat -p 8280:8280 \
     -e APP_NODE_ID=node-2 \
     -e DB_URL=jdbc:postgresql://<machine-A>:5432/chitchat -e DB_PASSWORD=<pw> \
     -e REDIS_HOST=<machine-A> -e REDIS_PASSWORD=<pw> \
     -e APP_TOKEN_PRIVATE_KEY=<base64 PKCS#8> -e APP_TOKEN_PUBLIC_KEY=<base64 X.509> \
     -e APP_WS_ALLOWED_ORIGINS=https://chat.example.com \
     -e APP_TOKEN_COOKIE_SECURE=true \
     chitchat-app:latest
   ```
   **Every node must share the same key pair**, or a token minted on one node won't verify on another.
3. In `web/nginx.conf`, point the upstream at the machines (`server 10.0.0.12:8280;` …) and rebuild the gateway.
4. Firewall Postgres (5432) and Redis (6379) so that only the app machines can reach them.

For Docker Swarm or Kubernetes, the same image and env vars apply. Run 3 replicas behind a service, since no sticky sessions are needed.

## Local development (no Docker for the app)

The app's defaults point at `localhost:5432` (Postgres, `postgres`/`12345`, database `chitchat`) and `localhost:6379` (Redis, password `12345`):

```bash
docker exec postgres psql -U postgres -c "create database chitchat"   # once, if not done yet
./mvnw spring-boot:run                        # API on http://localhost:8280/api
cd web && bun run dev                         # SPA on http://localhost:8273, proxies /api (+ WebSocket) to :8280
```

To run a second node locally: `SERVER_PORT=8281 APP_NODE_ID=dev-2 ./mvnw spring-boot:run`.

## Configuration

Every setting has a dev default in `src/main/resources/application.yaml`; override it with environment variables:

| Env var | Default | Notes |
|---|---|---|
| `APP_NODE_ID` | `local` | Shown in the UI, `X-Chitchat-Node` header, WebSocket `WELCOME` frame |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/chitchat` / `postgres` / `12345` | |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | `localhost` / `6379` / `12345` | |
| `APP_TOKEN_PRIVATE_KEY` / `APP_TOKEN_PUBLIC_KEY` | dev key pair | Ed25519, base64 DER. **Replace for any real deployment** (below) |
| `APP_TOKEN_ACCESS_DURATION` | `900` | seconds |
| `APP_TOKEN_REFRESH_DURATION` | `2592000` | seconds (30 days) |
| `APP_TOKEN_ROTATION_BEFORE_EXPIRE` | `604800` | rotate the refresh token in its last 7 days |
| `APP_TOKEN_COOKIE_SECURE` | `false` | set `true` behind HTTPS |
| `APP_WS_ALLOWED_ORIGINS` | `http://localhost:8273,http://localhost:8200` | comma-separated origin patterns for the WebSocket handshake |
| `SERVER_PORT` | `8280` | |

Generate a key pair:

```bash
openssl genpkey -algorithm ed25519 -out key.pem
openssl pkey -in key.pem -outform DER | base64 -w0          # APP_TOKEN_PRIVATE_KEY
openssl pkey -in key.pem -pubout -outform DER | base64 -w0  # APP_TOKEN_PUBLIC_KEY
```

## API

All paths are under `/api`. Everything except `/auth/*`, `/ws` and `/actuator/health` needs `Authorization: Bearer <accessToken>`. Errors are RFC 9457 problem details (`{status, detail}`).

| Method | Path | Body / query | Result |
|---|---|---|---|
| POST | `/auth/register` | `{username, displayName, password}` | 201 `{id, username, displayName}` |
| POST | `/auth/login` | `{username, password}` | `{accessToken}` + refresh cookie |
| POST | `/auth/refresh` | refresh cookie | `{accessToken}` (+ rotated cookie) / 401 |
| POST | `/auth/logout` | refresh cookie, optional Bearer | 204, cookie cleared, session deleted, the login's and the bearer's access tokens revoked for sockets |
| GET | `/rooms` | | `{rooms: [RoomView]}` |
| POST | `/rooms` | `{name}` | 201 `RoomView` (the caller becomes its super admin) |
| GET | `/rooms/{roomId}` | | `{room: RoomView, members: [{userId, username, displayName, joinedAt, lastReadMessageId, role}]}` |
| PATCH | `/rooms/{roomId}` | `{joinApproval}` | `RoomView` (super admin only) |
| DELETE | `/rooms/{roomId}` | | 204, soft-deletes the room (super admin only) |
| POST | `/rooms/join` | `{inviteCode}` | `{status: "JOINED", room: RoomView}`, or `{status: "PENDING", request: JoinRequest}` when the room needs approval (idempotent; a first join writes a `JOINED` message) |
| POST | `/rooms/{roomId}/invite` | | `RoomView` with a new code (admins; old links stop working) |
| POST | `/rooms/{roomId}/leave` | | 204, writes a `LEFT` message (the super admin gets 409) |
| PUT / DELETE | `/rooms/{roomId}/admins/{userId}` | | the member with role `ADMIN` / `MEMBER` (super admin only; the super admin's own role gets 409) |
| GET | `/rooms/{roomId}/requests` | | `{requests: [JoinRequest]}` (admins) |
| POST | `/rooms/{roomId}/requests/{requestId}/approve` / `reject` | | 204 (admins; 404 if already resolved). Approving writes a `JOINED` message |
| GET | `/rooms/requests` | | `{requests: [JoinRequest]}`: the caller's own pending requests |
| GET | `/rooms/{roomId}/messages` | `?before=<messageId>&limit=1..100` (default 50) | `{messages (oldest→newest), hasMore}` |
| POST | `/ws-ticket` | | `{ticket, expiresInSeconds}` (401 if the token is expired or revoked) |

`RoomView` = `{id, name, ownerId, owner, role, joinApproval, inviteCode (admins only, else null), createdAt}`. `role` is `SUPER_ADMIN`, `ADMIN` or `MEMBER`, and `owner` is `role == SUPER_ADMIN`. `JoinRequest` = `{id, roomId, roomName, userId, username, displayName, requestedAt}`.

A deleted room answers 404 everywhere, like a room you aren't in. A member who isn't an admin gets 403 on admin actions.

Validation: username `[a-z0-9_.]{3,30}` (case-folded), display name 1–50, password 8–100, room name 1–60, message 1–2000 characters. Invite codes are 10 Crockford base32 characters (no I/L/O/U).

### WebSocket protocol (`/api/ws?ticket=…`, JSON text frames)

| Client → server | |
|---|---|
| `{type:"AUTH", accessToken}` | renew this socket with a fresher access token of the same user; answered with `AUTHED` (or `ERROR FORBIDDEN`, keeping the old token; a revoked token closes the socket) |
| `{type:"SUBSCRIBE", roomId}` | start receiving a room's events (members only) |
| `{type:"UNSUBSCRIBE", roomId}` | |
| `{type:"SEND", roomId, content, clientId}` | `clientId` (`[A-Za-z0-9_-]{1,64}`, the SPA uses a UUID) is stored with the message and makes `SEND` idempotent: resending the same one returns the stored message in the `ACK` instead of creating a duplicate |
| `{type:"TYPING", roomId}` | "I'm typing"; broadcast to the room, not stored (members only) |
| `{type:"READ", roomId, messageId}` | move your read cursor forward to `messageId` (must be in that room); an older id is ignored |
| `{type:"PING"}` | keep-alive; the SPA sends one every 25 s (the server drops sockets idle for 90 s) |

| Server → client | |
|---|---|
| `WELCOME {nodeId, userId, expiresInSeconds}` | after connect; the client then (re)subscribes and reloads history. `expiresInSeconds` is what's left of the access token the ticket came from |
| `AUTHED {expiresInSeconds}` | the socket now expires with the token sent in `AUTH` |
| `SUBSCRIBED` / `UNSUBSCRIBED {roomId}` | |
| `ACK {clientId, message}` | your message was stored |
| `MESSAGE {roomId, message}` | a message in a subscribed room (including your own, from every node) |
| `MEMBER_JOINED {roomId, member, message}` / `MEMBER_LEFT {roomId, userId, message}` | `message` is the stored `JOINED` / `LEFT` notice |
| `TYPING {roomId, userId}` | a member is typing (your own come back too; the SPA ignores them) |
| `READ {roomId, userId, messageId}` | a member's read cursor moved forward |
| `MEMBER_ROLE_CHANGED {roomId, userId, member}` | a member became or stopped being an admin |
| `ROOM_UPDATED {roomId, joinApproval}` | the super admin changed the room's settings |
| `ROOM_DELETED {roomId}` | the room was deleted; the server unsubscribes every socket from it |
| `JOIN_REQUESTED` / `JOIN_REQUEST_CLOSED {roomId, userId, request}` | to the room's admins only: a new request, or one that was approved, rejected or replaced by a direct join |
| `JOIN_APPROVED` / `JOIN_REJECTED {roomId, userId, request}` | to the requester only, on every one of their sockets |
| `ERROR {code, error, clientId?, roomId?}` | `BAD_FRAME`, `INVALID`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`, `SERVER_ERROR` |
| `PONG` | |
| close code `4401` | reason `Access token expired` (no renewal in time) or `Access token revoked` (logout). The SPA reconnects with a new ticket (refreshing its token on a 401), and goes to the login page if it can't refresh |

Every message (`ACK`, `MESSAGE`, member events, history) is `{id, roomId, senderId, senderUsername, senderDisplayName, content, createdAt, clientId, kind}`, where `kind` is `TEXT`, `JOINED` or `LEFT` (notices have empty `content` and their sender is the member who joined or left). The full walkthrough is in [docs/websocket.md](docs/websocket.md).

## Code layout

The backend follows qlaundry's clean architecture, packaged as layers inside one Maven module (`org.example.chitchat`):

```
domain/    records + validation (Username, RoomName, InviteCode, MessageContent, ChatEvent…), exceptions
core/      use cases: XxxUseCase / DefaultXxxUseCase / XxxRequest / XxxResponse / XxxPresenter,
           ports (UserGateway, RoomGateway, MessageGateway, SessionGateway, CacheHandler, ChatPublisher, TokenProcessor, TokenRevocation…)
           auth/{register,login,refresh,logout}
           room/{create,list,detail,join,invite,leave,subscribe,admin,settings,delete,request}
           message/{send,history,typing,read}  realtime/{ticket,redeem,authenticate}
gateway/   JPA entities/repositories + Jpa*Gateway, RedisCacheHandler, RedisChatPublisher, RedisTokenRevocation
web/       controllers, presenters, Spring config (security, use-case wiring), WebSocket handler,
           ChatSessionRegistry (this node's sockets, by room, token id and user), RedisChatSubscriber,
           RedisTokenRevokedSubscriber, SocketExpirySweeper
```

### Module rules (Spring Modulith)

This is qlaundry's layering (`*-domain`, `*-core`, `*-gateway`, `*-web-service` Maven modules) inside one Maven module. [Spring Modulith](https://spring.io/projects/spring-modulith) 2.2.0 enforces the boundaries that qlaundry's poms enforce. Each direct subpackage of `org.example.chitchat` is a module, and `ModularityTest` checks them all with the unit tests:

| Module | May depend on | Declared in |
|---|---|---|
| `domain` | the JDK only | `domain/package-info.java` + ArchUnit rule in `ModularityTest` |
| `core` | the JDK, Lombok and `domain`: use cases, port interfaces (gateways and tools) and logic-only helpers, no framework, DB, cache or web code | `core/package-info.java` + ArchUnit rule in `ModularityTest` |
| `gateway` | `core`, `domain` | `gateway/package-info.java` |
| `web` | `core`, `domain`, `gateway` (`web/config` wires the Redis beans and channel names) | `web/package-info.java` |

`domain`, `core` and `gateway` are open modules: every subpackage is visible to the modules allowed to use them, so no `package-info.java` is needed below the layer packages. IntelliJ's Spring Modulith support reads the same annotations, so the IDE and the build agree. The annotation is the only Spring Modulith code in `core` and `domain`. It sits on the package declaration, and `spring-modulith-api` holds annotations only, with its Spring dependencies optional, so no class in these layers uses a framework. Modulith checks dependencies between modules but not libraries, so two ArchUnit rules in `ModularityTest` also check that `core` classes use only the JDK, Lombok, `core` and `domain`, and `domain` classes only the JDK and `domain`. `ApplicationModules.verify()` checks the declared dependencies and rejects cycles.

Tool interfaces (`CacheHandler`, `TokenProcessor`, `PasswordTool`…) live in `core/tools`. Their framework-backed implementations live outside core, as in qlaundry: JWT, Argon2, ULID and invite codes in `web/tools`, Redis in `gateway`. Use cases depend only on interfaces. A collaborator with plain logic over ports stays in core as an interface plus a `Default…` implementation (`RoomMembership`, `RoomNotifier`, `SessionCache`, `InviteCodeIssuer`), and has its own unit test.

Use cases are plain POJOs wired in `web/config/UseCaseConfig.java`. Gateways are per aggregate rather than per use case. `RedisChatPublisher` publishes after the surrounding transaction commits (or right away when there is none), so other nodes never see an event before its row is visible.

Roles live in `room_members.role`, the join approval switch in `rooms.join_approval`, pending requests in `join_requests` (one per room and user), and deletion in `rooms.deleted_at` (migration `V4`). Every room query skips deleted rooms. Admin checks read the role from Postgres, not from the membership cache, so a removed admin loses their rights at once. Deleting a room also clears its members' cached membership after the commit.

Redis keys:

| Key | Value | TTL |
|---|---|---|
| `chitchat:session:refresh:<sha256>` | session JSON | ≤ 3 h |
| `chitchat:session:access:<sha256>` | current access token | access lifetime − 45 s |
| `chitchat:session:rotated:<sha256>` | rotated `{accessToken, refreshToken}` | 60 s |
| `chitchat:session:rotating:<sha256>` | rotation lock | 30 s |
| `chitchat:room:member:<roomId>:<userId>` | `1` (positive membership only) | 10 min, deleted on leave |
| `chitchat:ws:ticket:<ticket>` | `{principal, tokenId, expiresAt}` JSON (the access token's grant) | 30 s, deleted on use |
| `chitchat:auth:revoked:<jti>` | `1` | the token's remaining lifetime |
| channel `chitchat:chat:room:<roomId>` | Pub/Sub `ChatEvent` JSON | |
| channel `chitchat:chat:user:<userId>` | Pub/Sub `ChatEvent` JSON for one user | |
| channel `chitchat:auth:revoked` | Pub/Sub revoked `jti` | |

Frontend (`web/src`): `core/auth` (token store, single-flight refresh, session events), `core/http/httpClient.ts`, `core/realtime/chatSocket.ts` (ticket, renewal with `AUTH`, reconnect with backoff, resubscribe, ping), `features/auth`, `features/rooms` (layout with unread counts, room page, join page).

## Tests

```bash
./mvnw test                                    # 108 unit tests: every use case and core collaborator (Mockito, no infra needed) + module rules
cd web && bun run build                        # type-check + bundle
node scripts/cross-node-check.mjs              # end-to-end against the running 3-node cluster (54 checks)
```

Unit tests are BDD style:
- Each test covers one class; every dependency is a mock.
- Mocks, captors, the object under test and the soft assertions come from annotations (`@Mock`, `@Captor`, `@InjectMocks`, `@InjectSoftAssertions BDDSoftAssertions softly`).
- Stubs are `willReturn(x).given(mock).method(..)`, written inline in each test (no stub helpers or stubbing `@BeforeEach`).
- Mockito checks are `then(mock).should()..`.
- Assertions are AssertJ BDD soft assertions: `softly.then(..)` and `softly.thenThrownBy(..)`.
- Each test is named `given<Context>_when<Action>_then<Outcome>` (or `given<Context>_then<Outcome>`), with one scenario per test.

## Known limits

- Logout closes sockets, not REST: the revoked access token still works for REST calls until it expires (≤ 15 min). A socket still on an access token from before the last refresh-token rotation is not found by logout either, and lives until that token expires. Logging out one device leaves the user's other devices logged in; there is no "log out everywhere". See [Socket auth lifetime](docs/websocket.md#socket-auth-lifetime).
- Every node receives every room's events (one pattern subscription) and drops the ones no local socket watches. That is fine for 3 nodes; for many nodes, see [scaling options](docs/websocket.md#why-every-node-gets-every-event-and-how-to-scale-past-it).
- Unconfirmed messages are resent after a reconnect, but only while their room stays open. Switching rooms or reloading before confirmation drops a bubble the server never received ([details](docs/websocket.md#known-gaps)).
- Postgres and Redis are single instances, so they are the points of failure. For HA, use managed or replicated Postgres and Redis Sentinel or Cluster. The apps only need the connection settings changed.
- Login has no rate limiting or CAPTCHA (qlaundry's login challenge was left out on purpose).
