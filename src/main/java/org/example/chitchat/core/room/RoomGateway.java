package org.example.chitchat.core.room;

import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomGateway{
	Room save(Room room);

	Optional<Room> findById(String roomId);

	Optional<Room> findByInviteCode(String inviteCode);

	boolean existsByInviteCode(String inviteCode);

	List<Room> findByMember(String userId);

	boolean addMember(String roomId, String userId, Instant joinedAt);

	void removeMember(String roomId, String userId);

	boolean isMember(String roomId, String userId);

	List<RoomMember> findMembers(String roomId);

	Optional<RoomMember> findMember(String roomId, String userId);

	boolean markRead(String roomId, String userId, String messageId);
}
