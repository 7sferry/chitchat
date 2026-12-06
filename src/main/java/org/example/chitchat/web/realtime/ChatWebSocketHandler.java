package org.example.chitchat.web.realtime;

import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.core.message.read.MarkReadRequest;
import org.example.chitchat.core.message.read.MarkReadUseCase;
import org.example.chitchat.core.message.send.SendMessageRequest;
import org.example.chitchat.core.message.send.SendMessageUseCase;
import org.example.chitchat.core.message.typing.TypingRequest;
import org.example.chitchat.core.message.typing.TypingUseCase;
import org.example.chitchat.core.realtime.authenticate.AuthenticateSocketPresenter;
import org.example.chitchat.core.realtime.authenticate.AuthenticateSocketRequest;
import org.example.chitchat.core.realtime.authenticate.AuthenticateSocketUseCase;
import org.example.chitchat.core.room.subscribe.SubscribeRoomRequest;
import org.example.chitchat.core.room.subscribe.SubscribeRoomUseCase;
import org.example.chitchat.core.tools.AccessTokenReader;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Slf4j
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler{
	private final ChatSessionRegistry registry;
	private final SubscribeRoomUseCase subscribeRoomUseCase;
	private final SendMessageUseCase sendMessageUseCase;
	private final TypingUseCase typingUseCase;
	private final MarkReadUseCase markReadUseCase;
	private final AuthenticateSocketUseCase authenticateSocketUseCase;
	private final AccessTokenReader accessTokenReader;
	private final ObjectMapper objectMapper;
	private final String nodeId;

	public ChatWebSocketHandler(ChatSessionRegistry registry, SubscribeRoomUseCase subscribeRoomUseCase,
	                            SendMessageUseCase sendMessageUseCase, TypingUseCase typingUseCase,
	                            MarkReadUseCase markReadUseCase, AuthenticateSocketUseCase authenticateSocketUseCase,
	                            AccessTokenReader accessTokenReader, ObjectMapper objectMapper,
	                            @Value("${app.node-id}") String nodeId){
		this.registry = registry;
		this.subscribeRoomUseCase = subscribeRoomUseCase;
		this.sendMessageUseCase = sendMessageUseCase;
		this.typingUseCase = typingUseCase;
		this.markReadUseCase = markReadUseCase;
		this.authenticateSocketUseCase = authenticateSocketUseCase;
		this.accessTokenReader = accessTokenReader;
		this.objectMapper = objectMapper;
		this.nodeId = nodeId;
	}

	@Override
	public void afterConnectionEstablished(@NonNull WebSocketSession session){
		AccessGrant grant = (AccessGrant) session.getAttributes().get(TicketHandshakeInterceptor.GRANT_ATTRIBUTE);
		try{
			authenticateSocketUseCase.execute(new AuthenticateSocketRequest(null, grant), new SocketAuthPresenter(session, false));
		} catch(ForbiddenException | UnauthorizedException e){
			closeQuietly(session, new CloseStatus(4401, e.getMessage()));
		}
	}

	@Override
	protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message){
		String sessionId = session.getId();
		if(registry.closeIfExpired(sessionId, Instant.now())){
			return;
		}
		Optional<AuthPrincipal> principal = registry.principal(sessionId);
		if(principal.isEmpty()){
			return;
		}
		InboundFrame frame;
		try{
			frame = objectMapper.readValue(message.getPayload(), InboundFrame.class);
		} catch(JacksonException e){
			registry.send(sessionId, OutboundFrame.error(null, null, "BAD_FRAME", "Frame is malformed"));
			return;
		}
		if(frame == null || frame.type() == null){
			registry.send(sessionId, OutboundFrame.error(null, null, "BAD_FRAME", "Frame type is required"));
			return;
		}
		try{
			handle(session, frame, principal.get());
		} catch(InvalidInputException e){
			registry.send(sessionId, OutboundFrame.error(frame.clientId(), frame.roomId(), "INVALID", e.getMessage()));
		} catch(ConflictException e){
			registry.send(sessionId, OutboundFrame.error(frame.clientId(), frame.roomId(), "CONFLICT", e.getMessage()));
		} catch(NotFoundException e){
			registry.send(sessionId, OutboundFrame.error(frame.clientId(), frame.roomId(), "NOT_FOUND", e.getMessage()));
		} catch(ForbiddenException | UnauthorizedException e){
			registry.send(sessionId, OutboundFrame.error(frame.clientId(), frame.roomId(), "FORBIDDEN", e.getMessage()));
		} catch(RuntimeException e){
			log.error("failed to handle {} frame", frame.type(), e);
			registry.send(sessionId, OutboundFrame.error(frame.clientId(), frame.roomId(), "SERVER_ERROR",
					"Something went wrong, try again"));
		}
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, @NonNull CloseStatus status){
		registry.unregister(session.getId());
	}

	@Override
	public void handleTransportError(WebSocketSession session, @NonNull Throwable exception){
		log.debug("websocket transport error on {}", session.getId(), exception);
	}

	private void handle(WebSocketSession session, InboundFrame frame, AuthPrincipal principal){
		String sessionId = session.getId();
		switch(frame.type()){
			case AUTH -> authenticateSocketUseCase.execute(
					new AuthenticateSocketRequest(principal.userId(), accessTokenReader.read(frame.accessToken()).orElse(null)),
					new SocketAuthPresenter(session, true));
			case SUBSCRIBE -> subscribeRoomUseCase.execute(new SubscribeRoomRequest(principal.userId(), frame.roomId()),
					roomId -> {
						registry.subscribe(sessionId, roomId);
						registry.send(sessionId, OutboundFrame.subscribed(roomId));
					});
			case UNSUBSCRIBE -> {
				registry.unsubscribe(sessionId, frame.roomId());
				registry.send(sessionId, OutboundFrame.unsubscribed(frame.roomId()));
			}
			case SEND -> sendMessageUseCase.execute(new SendMessageRequest(principal, frame.roomId(), frame.content(), frame.clientId()),
					response -> registry.send(sessionId, OutboundFrame.ack(frame.clientId(), response.message())));
			case TYPING -> typingUseCase.execute(new TypingRequest(principal.userId(), frame.roomId()), () -> {
			});
			case READ -> markReadUseCase.execute(new MarkReadRequest(principal.userId(), frame.roomId(), frame.messageId()),
					() -> {
					});
			case PING -> registry.send(sessionId, OutboundFrame.pong());
		}
	}

	private static long secondsUntil(Instant expiresAt){
		return Math.max(0, Duration.between(Instant.now(), expiresAt).toSeconds());
	}

	private static void closeQuietly(WebSocketSession session, CloseStatus status){
		try{
			session.close(status);
		} catch(IOException | IllegalStateException e){
			log.debug("failed to close websocket session {}", session.getId(), e);
		}
	}

	private final class SocketAuthPresenter implements AuthenticateSocketPresenter{
		private final WebSocketSession session;
		private final boolean renewing;

		private SocketAuthPresenter(WebSocketSession session, boolean renewing){
			this.session = session;
			this.renewing = renewing;
		}

		@Override
		public void present(AccessGrant grant){
			long expiresInSeconds = secondsUntil(grant.expiresAt());
			if(renewing){
				if(registry.renew(session.getId(), grant)){
					registry.send(session.getId(), OutboundFrame.authed(expiresInSeconds));
				}
				return;
			}
			registry.register(session, grant);
			registry.send(session.getId(), OutboundFrame.welcome(nodeId, grant.principal().userId(), expiresInSeconds));
		}

		@Override
		public void presentRevoked(){
			closeQuietly(session, ChatSessionRegistry.ACCESS_REVOKED);
		}
	}
}
