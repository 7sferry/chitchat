package org.example.chitchat.core.room;

import org.example.chitchat.domain.room.Room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomView(String id, String name, String ownerId, boolean owner, String inviteCode, Instant createdAt){

	public static RoomView of(Room room, String viewerId){
		boolean owner = room.isOwnedBy(viewerId);
		return new RoomView(room.id(), room.name(), room.ownerId(), owner, owner ? room.inviteCode() : null,
				room.createdAt());
	}
}
