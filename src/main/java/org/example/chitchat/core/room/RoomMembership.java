package org.example.chitchat.core.room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomMembership{
	boolean isMember(String roomId, String userId);

	void requireMember(String roomId, String userId);

	void forget(String roomId, String userId);
}
