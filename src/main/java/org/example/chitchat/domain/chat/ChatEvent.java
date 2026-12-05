package org.example.chitchat.domain.chat;

import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ChatEvent(ChatEventType type, String roomId, ChatMessage message, RoomMember member, String userId,
                        String messageId){

	public static ChatEvent messageSent(ChatMessage message){
		return new ChatEvent(ChatEventType.MESSAGE, message.roomId(), message, null, message.senderId(), null);
	}

	public static ChatEvent memberJoined(RoomMember member, ChatMessage message){
		return new ChatEvent(ChatEventType.MEMBER_JOINED, message.roomId(), message, member, member.userId(), null);
	}

	public static ChatEvent memberLeft(ChatMessage message){
		return new ChatEvent(ChatEventType.MEMBER_LEFT, message.roomId(), message, null, message.senderId(), null);
	}

	public static ChatEvent typing(String roomId, String userId){
		return new ChatEvent(ChatEventType.TYPING, roomId, null, null, userId, null);
	}

	public static ChatEvent read(String roomId, String userId, String messageId){
		return new ChatEvent(ChatEventType.READ, roomId, null, null, userId, messageId);
	}
}
