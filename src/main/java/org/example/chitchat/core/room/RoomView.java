package org.example.chitchat.core.room;

import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomView(String id, String name, String ownerId, boolean owner, MemberRole role, boolean joinApproval,
                       String inviteCode, Instant createdAt){
	public static RoomView of(Room room, MemberRole role){
		boolean moderator = role != null && role.canModerate();
		return new RoomView(room.id(), room.name(), room.ownerId(), role == MemberRole.SUPER_ADMIN, role,
				room.joinApproval(), moderator ? room.inviteCode() : null, room.createdAt());
	}
}
