package org.example.chitchat.domain.chat;

import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ChatEvent(ChatEventType type, String roomId, ChatMessage message, RoomMember member, String userId,
                        String messageId, JoinRequest request, Boolean joinApproval){
	public static ChatEvent messageSent(ChatMessage message){
		return new ChatEvent(ChatEventType.MESSAGE, message.roomId(), message, null, message.senderId(), null, null, null);
	}

	public static ChatEvent memberJoined(RoomMember member, ChatMessage message){
		return new ChatEvent(ChatEventType.MEMBER_JOINED, message.roomId(), message, member, member.userId(), null, null,
				null);
	}

	public static ChatEvent memberLeft(ChatMessage message){
		return new ChatEvent(ChatEventType.MEMBER_LEFT, message.roomId(), message, null, message.senderId(), null, null,
				null);
	}

	public static ChatEvent roleChanged(String roomId, RoomMember member){
		return new ChatEvent(ChatEventType.MEMBER_ROLE_CHANGED, roomId, null, member, member.userId(), null, null, null);
	}

	public static ChatEvent typing(String roomId, String userId){
		return new ChatEvent(ChatEventType.TYPING, roomId, null, null, userId, null, null, null);
	}

	public static ChatEvent read(String roomId, String userId, String messageId){
		return new ChatEvent(ChatEventType.READ, roomId, null, null, userId, messageId, null, null);
	}

	public static ChatEvent roomUpdated(String roomId, boolean joinApproval){
		return new ChatEvent(ChatEventType.ROOM_UPDATED, roomId, null, null, null, null, null, joinApproval);
	}

	public static ChatEvent roomDeleted(String roomId){
		return new ChatEvent(ChatEventType.ROOM_DELETED, roomId, null, null, null, null, null, null);
	}

	public static ChatEvent joinRequested(JoinRequest request){
		return of(ChatEventType.JOIN_REQUESTED, request);
	}

	public static ChatEvent joinRequestClosed(JoinRequest request){
		return of(ChatEventType.JOIN_REQUEST_CLOSED, request);
	}

	public static ChatEvent joinApproved(JoinRequest request){
		return of(ChatEventType.JOIN_APPROVED, request);
	}

	public static ChatEvent joinRejected(JoinRequest request){
		return of(ChatEventType.JOIN_REJECTED, request);
	}

	private static ChatEvent of(ChatEventType type, JoinRequest request){
		return new ChatEvent(type, request.roomId(), null, null, request.userId(), null, request, null);
	}
}
