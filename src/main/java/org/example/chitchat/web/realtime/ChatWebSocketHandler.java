package org.example.chitchat.web.realtime;

import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.core.message.read.MarkReadRequest;
import org.example.chitchat.core.message.read.MarkReadUseCase;
import org.example.chitchat.core.message.send.SendMessageRequest;
import org.example.chitchat.core.message.send.SendMessageUseCase;
import org.example.chitchat.core.message.typing.TypingRequest;
import org.example.chitchat.core.message.typing.TypingUseCase;
import org.example.chitchat.core.room.subscribe.SubscribeRoomRequest;
import org.example.chitchat.core.room.subscribe.SubscribeRoomUseCase;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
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
	private final ObjectMapper objectMapper;
	private final String nodeId;

	public ChatWebSocketHandler(ChatSessionRegistry registry, SubscribeRoomUseCase subscribeRoomUseCase,
	                            SendMessageUseCase sendMessageUseCase, TypingUseCase typingUseCase,
	                            MarkReadUseCase markReadUseCase, ObjectMapper objectMapper,
	                            @Value("${app.node-id}") String nodeId){
		this.registry = registry;
		this.subscribeRoomUseCase = subscribeRoomUseCase;
		this.sendMessageUseCase = sendMessageUseCase;
		this.typingUseCase = typingUseCase;
		this.markReadUseCase = markReadUseCase;
		this.objectMapper = objectMapper;
		this.nodeId = nodeId;
	}

	@Override
	public void afterConnectionEstablished(@NonNull WebSocketSession session){
		registry.register(session);
		registry.send(session.getId(), OutboundFrame.welcome(nodeId, principal(session).userId()));
	}

	@Override
	protected void handleTextMessage(@NonNull WebSocketSession session, TextMessage message){
		InboundFrame frame;
		try{
			frame = objectMapper.readValue(message.getPayload(), InboundFrame.class);
		} catch(JacksonException e){
			registry.send(session.getId(), OutboundFrame.error(null, null, "BAD_FRAME", "Frame is malformed"));
			return;
		}
		if(frame == null || frame.type() == null){
			registry.send(session.getId(), OutboundFrame.error(null, null, "BAD_FRAME", "Frame type is required"));
			return;
		}
		try{
			handle(session, frame);
		} catch(InvalidInputException e){
			registry.send(session.getId(), OutboundFrame.error(frame.clientId(), frame.roomId(), "INVALID", e.getMessage()));
		} catch(ConflictException e){
			registry.send(session.getId(), OutboundFrame.error(frame.clientId(), frame.roomId(), "CONFLICT", e.getMessage()));
		} catch(NotFoundException e){
			registry.send(session.getId(), OutboundFrame.error(frame.clientId(), frame.roomId(), "NOT_FOUND", e.getMessage()));
		} catch(ForbiddenException | UnauthorizedException e){
			registry.send(session.getId(), OutboundFrame.error(frame.clientId(), frame.roomId(), "FORBIDDEN", e.getMessage()));
		} catch(RuntimeException e){
			log.error("failed to handle {} frame", frame.type(), e);
			registry.send(session.getId(), OutboundFrame.error(frame.clientId(), frame.roomId(), "SERVER_ERROR",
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

	private void handle(WebSocketSession session, InboundFrame frame){
		AuthPrincipal principal = principal(session);
		switch(frame.type()){
			case SUBSCRIBE -> subscribeRoomUseCase.execute(new SubscribeRoomRequest(principal.userId(), frame.roomId()),
					roomId -> {
						registry.subscribe(session.getId(), roomId);
						registry.send(session.getId(), OutboundFrame.subscribed(roomId));
					});
			case UNSUBSCRIBE -> {
				registry.unsubscribe(session.getId(), frame.roomId());
				registry.send(session.getId(), OutboundFrame.unsubscribed(frame.roomId()));
			}
			case SEND -> sendMessageUseCase.execute(new SendMessageRequest(principal, frame.roomId(), frame.content(), frame.clientId()),
					response -> registry.send(session.getId(), OutboundFrame.ack(frame.clientId(), response.message())));
			case TYPING -> typingUseCase.execute(new TypingRequest(principal.userId(), frame.roomId()), () -> {
			});
			case READ -> markReadUseCase.execute(new MarkReadRequest(principal.userId(), frame.roomId(), frame.messageId()),
					() -> {
					});
			case PING -> registry.send(session.getId(), OutboundFrame.pong());
		}
	}

	private static AuthPrincipal principal(WebSocketSession session){
		return (AuthPrincipal) session.getAttributes().get(TicketHandshakeInterceptor.PRINCIPAL_ATTRIBUTE);
	}
}
