package org.example.chitchat.domain.message;

import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ChatMessage(String id, String roomId, String senderId, String senderUsername, String senderDisplayName,
                          String content, Instant createdAt, String clientId, MessageKind kind){

	public static ChatMessage membership(String id, String roomId, RoomMember member, MessageKind kind, Instant createdAt){
		return new ChatMessage(id, roomId, member.userId(), member.username(), member.displayName(), "", createdAt, id,
				kind);
	}
}
