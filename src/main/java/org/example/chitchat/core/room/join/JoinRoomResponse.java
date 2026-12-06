package org.example.chitchat.core.room.join;

import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.room.JoinRequest;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record JoinRoomResponse(JoinStatus status, RoomView room, JoinRequest request){
	public static JoinRoomResponse joined(RoomView room){
		return new JoinRoomResponse(JoinStatus.JOINED, room, null);
	}

	public static JoinRoomResponse pending(JoinRequest request){
		return new JoinRoomResponse(JoinStatus.PENDING, null, request);
	}
}
