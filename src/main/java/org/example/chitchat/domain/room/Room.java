package org.example.chitchat.domain.room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record Room(String id, String name, String ownerId, String inviteCode, Instant createdAt){

	public static Room create(String id, RoomName name, String ownerId, InviteCode inviteCode, Instant createdAt){
		return new Room(id, name.value(), ownerId, inviteCode.value(), createdAt);
	}

	public boolean isOwnedBy(String userId){
		return ownerId.equals(userId);
	}

	public Room withInviteCode(InviteCode newInviteCode){
		return new Room(id, name, ownerId, newInviteCode.value(), createdAt);
	}
}
