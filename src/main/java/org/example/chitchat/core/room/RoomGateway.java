package org.example.chitchat.core.room;

import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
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

	List<MemberRoom> findByMember(String userId);

	boolean addMember(String roomId, String userId, Instant joinedAt, MemberRole role);

	void removeMember(String roomId, String userId);

	boolean isMember(String roomId, String userId);

	List<RoomMember> findMembers(String roomId);

	Optional<RoomMember> findMember(String roomId, String userId);

	boolean setRole(String roomId, String userId, MemberRole role);

	boolean markRead(String roomId, String userId, String messageId);

	boolean addJoinRequest(String id, String roomId, String userId, Instant requestedAt);

	Optional<JoinRequest> findJoinRequest(String requestId);

	Optional<JoinRequest> findJoinRequest(String roomId, String userId);

	List<JoinRequest> findJoinRequests(String roomId);

	List<JoinRequest> findJoinRequestsOf(String userId);

	boolean removeJoinRequest(String requestId);
}
