package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.chat.ChatEventType;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatSessionRegistry{
	public static final CloseStatus ACCESS_EXPIRED = new CloseStatus(4401, "Access token expired");
	public static final CloseStatus ACCESS_REVOKED = new CloseStatus(4401, "Access token revoked");
	private static final int SEND_TIME_LIMIT_MILLIS = 10_000;
	private static final int BUFFER_SIZE_LIMIT_BYTES = 512 * 1024;

	private final ObjectMapper objectMapper;
	private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> roomSessions = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> sessionRooms = new ConcurrentHashMap<>();
	private final Map<String, AccessGrant> grants = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> tokenSessions = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> userSessions = new ConcurrentHashMap<>();

	public void register(WebSocketSession session, AccessGrant grant){
		String sessionId = session.getId();
		sessions.put(sessionId, new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MILLIS,
				BUFFER_SIZE_LIMIT_BYTES));
		sessionRooms.put(sessionId, ConcurrentHashMap.newKeySet());
		grants.put(sessionId, grant);
		tokenSessions.computeIfAbsent(grant.tokenId(), _ -> ConcurrentHashMap.newKeySet()).add(sessionId);
		userSessions.computeIfAbsent(grant.principal().userId(), _ -> ConcurrentHashMap.newKeySet()).add(sessionId);
	}

	public boolean renew(String sessionId, AccessGrant grant){
		if(!sessions.containsKey(sessionId)){
			return false;
		}
		tokenSessions.computeIfAbsent(grant.tokenId(), _ -> ConcurrentHashMap.newKeySet()).add(sessionId);
		AccessGrant previous = grants.put(sessionId, grant);
		if(previous != null && !previous.tokenId().equals(grant.tokenId())){
			removeFrom(tokenSessions, previous.tokenId(), sessionId);
		}
		return true;
	}

	public Optional<AuthPrincipal> principal(String sessionId){
		return Optional.ofNullable(grants.get(sessionId)).map(AccessGrant::principal);
	}

	public boolean closeIfExpired(String sessionId, Instant now){
		AccessGrant grant = grants.get(sessionId);
		if(grant == null || now.isBefore(grant.expiresAt())){
			return false;
		}
		close(sessionId, ACCESS_EXPIRED);
		return true;
	}

	public void closeExpired(Instant now){
		for(String sessionId : Set.copyOf(sessions.keySet())){
			closeIfExpired(sessionId, now);
		}
	}

	public void closeRevoked(String tokenId){
		Set<String> revoked = tokenSessions.get(tokenId);
		if(revoked == null){
			return;
		}
		for(String sessionId : Set.copyOf(revoked)){
			close(sessionId, ACCESS_REVOKED);
		}
	}

	public Set<String> tokenIds(){
		return Set.copyOf(tokenSessions.keySet());
	}

	public void unregister(String sessionId){
		sessions.remove(sessionId);
		AccessGrant grant = grants.remove(sessionId);
		if(grant != null){
			removeFrom(tokenSessions, grant.tokenId(), sessionId);
			removeFrom(userSessions, grant.principal().userId(), sessionId);
		}
		Set<String> rooms = sessionRooms.remove(sessionId);
		if(rooms != null){
			rooms.forEach(roomId -> removeFromRoom(roomId, sessionId));
		}
	}

	public void subscribe(String sessionId, String roomId){
		Set<String> rooms = sessionRooms.get(sessionId);
		if(rooms == null){
			return;
		}
		rooms.add(roomId);
		roomSessions.computeIfAbsent(roomId, _ -> ConcurrentHashMap.newKeySet()).add(sessionId);
	}

	public void unsubscribe(String sessionId, String roomId){
		Set<String> rooms = sessionRooms.get(sessionId);
		if(rooms != null){
			rooms.remove(roomId);
		}
		removeFromRoom(roomId, sessionId);
	}

	public void send(String sessionId, OutboundFrame frame){
		WebSocketSession session = sessions.get(sessionId);
		if(session != null){
			sendText(session, objectMapper.writeValueAsString(frame));
		}
	}

	public void dispatch(ChatEvent event){
		Set<String> subscribers = roomSessions.get(event.roomId());
		if(subscribers == null || subscribers.isEmpty()){
			return;
		}
		String payload = objectMapper.writeValueAsString(OutboundFrame.of(event));
		Instant now = Instant.now();
		for(String sessionId : Set.copyOf(subscribers)){
			WebSocketSession session = sessions.get(sessionId);
			if(session == null || closeIfExpired(sessionId, now)){
				continue;
			}
			sendText(session, payload);
			if(event.type() == ChatEventType.ROOM_DELETED
					|| event.type() == ChatEventType.MEMBER_LEFT && isUser(sessionId, event.userId())){
				unsubscribe(sessionId, event.roomId());
			}
		}
	}

	public void dispatchToUser(String userId, ChatEvent event){
		Set<String> targets = userSessions.get(userId);
		if(targets == null || targets.isEmpty()){
			return;
		}
		String payload = objectMapper.writeValueAsString(OutboundFrame.of(event));
		Instant now = Instant.now();
		for(String sessionId : Set.copyOf(targets)){
			WebSocketSession session = sessions.get(sessionId);
			if(session != null && !closeIfExpired(sessionId, now)){
				sendText(session, payload);
			}
		}
	}

	public int sessionCount(){
		return sessions.size();
	}

	public void close(String sessionId, CloseStatus status){
		WebSocketSession session = sessions.get(sessionId);
		if(session == null || !session.isOpen()){
			return;
		}
		try{
			session.close(status);
		} catch(IOException | IllegalStateException e){
			log.debug("failed to close websocket session {}", sessionId, e);
		}
	}

	private void removeFromRoom(String roomId, String sessionId){
		removeFrom(roomSessions, roomId, sessionId);
	}

	private static void removeFrom(Map<String, Set<String>> index, String key, String sessionId){
		index.computeIfPresent(key, (_, members) -> {
			members.remove(sessionId);
			return members.isEmpty() ? null : members;
		});
	}

	private boolean isUser(String sessionId, String userId){
		return principal(sessionId).map(AuthPrincipal::userId).filter(id -> id.equals(userId)).isPresent();
	}

	private static void sendText(WebSocketSession session, String payload){
		if(!session.isOpen()){
			return;
		}
		try{
			session.sendMessage(new TextMessage(payload));
		} catch(IOException | IllegalStateException e){
			log.debug("failed to send to websocket session {}", session.getId(), e);
		}
	}
}
