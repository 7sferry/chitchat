package org.example.chitchat.domain.chat;

import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ChatEvent(ChatEventType type, String roomId, ChatMessage message, RoomMember member, String userId){

	public static ChatEvent messageSent(ChatMessage message){
		return new ChatEvent(ChatEventType.MESSAGE, message.roomId(), message, null, message.senderId());
	}

	public static ChatEvent memberJoined(String roomId, RoomMember member){
		return new ChatEvent(ChatEventType.MEMBER_JOINED, roomId, null, member, member.userId());
	}

	public static ChatEvent memberLeft(String roomId, String userId){
		return new ChatEvent(ChatEventType.MEMBER_LEFT, roomId, null, null, userId);
	}
}
