package org.example.chitchat.domain.room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record Room(String id, String name, String ownerId, String inviteCode, boolean joinApproval, Instant createdAt,
                   Instant deletedAt){

	public static Room create(String id, RoomName name, String ownerId, InviteCode inviteCode, Instant createdAt){
		return new Room(id, name.value(), ownerId, inviteCode.value(), false, createdAt, null);
	}

	public boolean isOwnedBy(String userId){
		return ownerId.equals(userId);
	}

	public Room withInviteCode(InviteCode newInviteCode){
		return new Room(id, name, ownerId, newInviteCode.value(), joinApproval, createdAt, deletedAt);
	}

	public Room withJoinApproval(boolean required){
		return new Room(id, name, ownerId, inviteCode, required, createdAt, deletedAt);
	}

	public Room delete(Instant now){
		return new Room(id, name, ownerId, inviteCode, joinApproval, createdAt, now);
	}

	public boolean isDeleted(){
		return deletedAt != null;
	}
}
