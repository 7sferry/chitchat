package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.chat.ChatEventType;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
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
	private static final int SEND_TIME_LIMIT_MILLIS = 10_000;
	private static final int BUFFER_SIZE_LIMIT_BYTES = 512 * 1024;

	private final ObjectMapper objectMapper;
	private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> roomSessions = new ConcurrentHashMap<>();
	private final Map<String, Set<String>> sessionRooms = new ConcurrentHashMap<>();

	public void register(WebSocketSession session){
		sessions.put(session.getId(), new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MILLIS,
				BUFFER_SIZE_LIMIT_BYTES));
		sessionRooms.put(session.getId(), ConcurrentHashMap.newKeySet());
	}

	public void unregister(String sessionId){
		sessions.remove(sessionId);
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
		for(String sessionId : Set.copyOf(subscribers)){
			WebSocketSession session = sessions.get(sessionId);
			if(session == null){
				continue;
			}
			sendText(session, payload);
			if(event.type() == ChatEventType.MEMBER_LEFT && isUser(session, event.userId())){
				unsubscribe(sessionId, event.roomId());
			}
		}
	}

	public int sessionCount(){
		return sessions.size();
	}

	private void removeFromRoom(String roomId, String sessionId){
		roomSessions.computeIfPresent(roomId, (_, members) -> {
			members.remove(sessionId);
			return members.isEmpty() ? null : members;
		});
	}

	private static boolean isUser(WebSocketSession session, String userId){
		Object principal = session.getAttributes().get(TicketHandshakeInterceptor.PRINCIPAL_ATTRIBUTE);
		return principal instanceof AuthPrincipal authPrincipal && authPrincipal.userId().equals(userId);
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
