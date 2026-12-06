package org.example.chitchat.web.realtime;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OutboundFrame(OutboundFrameType type, String roomId, String clientId, ChatMessage message,
                            RoomMember member, String userId, String messageId, String nodeId, Long expiresInSeconds,
                            String code, String error){

	public static OutboundFrame welcome(String nodeId, String userId, long expiresInSeconds){
		return new OutboundFrame(OutboundFrameType.WELCOME, null, null, null, null, userId, null, nodeId, expiresInSeconds,
				null, null);
	}

	public static OutboundFrame authed(long expiresInSeconds){
		return new OutboundFrame(OutboundFrameType.AUTHED, null, null, null, null, null, null, null, expiresInSeconds, null,
				null);
	}

	public static OutboundFrame subscribed(String roomId){
		return new OutboundFrame(OutboundFrameType.SUBSCRIBED, roomId, null, null, null, null, null, null, null, null, null);
	}

	public static OutboundFrame unsubscribed(String roomId){
		return new OutboundFrame(OutboundFrameType.UNSUBSCRIBED, roomId, null, null, null, null, null, null, null, null, null);
	}

	public static OutboundFrame ack(String clientId, ChatMessage message){
		return new OutboundFrame(OutboundFrameType.ACK, message.roomId(), clientId, message, null, null, null, null, null,
				null, null);
	}

	public static OutboundFrame error(String clientId, String roomId, String code, String error){
		return new OutboundFrame(OutboundFrameType.ERROR, roomId, clientId, null, null, null, null, null, null, code, error);
	}

	public static OutboundFrame pong(){
		return new OutboundFrame(OutboundFrameType.PONG, null, null, null, null, null, null, null, null, null, null);
	}

	public static OutboundFrame of(ChatEvent event){
		OutboundFrameType type = switch(event.type()){
			case MESSAGE -> OutboundFrameType.MESSAGE;
			case MEMBER_JOINED -> OutboundFrameType.MEMBER_JOINED;
			case MEMBER_LEFT -> OutboundFrameType.MEMBER_LEFT;
			case TYPING -> OutboundFrameType.TYPING;
			case READ -> OutboundFrameType.READ;
		};
		return new OutboundFrame(type, event.roomId(), null, event.message(), event.member(), event.userId(),
				event.messageId(), null, null, null, null);
	}
}
