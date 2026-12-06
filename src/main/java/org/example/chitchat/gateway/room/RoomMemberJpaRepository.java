package org.example.chitchat.gateway.room;

import org.example.chitchat.domain.room.RoomMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomMemberJpaRepository extends JpaRepository<RoomMemberJpa, String>{
	@Query("""
			select count(m) > 0 from RoomMemberJpa m join RoomJpa r on r.id = m.roomId
			where m.roomId = :roomId and m.userId = :userId and r.deletedAt is null
			""")
	boolean isActiveMember(@Param("roomId") String roomId, @Param("userId") String userId);

	@Transactional
	@Modifying
	@Query(value = """
			insert into room_members (id, room_id, user_id, joined_at, role)
			values (:id, :roomId, :userId, :joinedAt, :role)
			on conflict (room_id, user_id) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("id") String id, @Param("roomId") String roomId, @Param("userId") String userId,
	                   @Param("joinedAt") Instant joinedAt, @Param("role") String role);

	@Transactional
	@Modifying
	@Query(value = "update room_members set role = :role where room_id = :roomId and user_id = :userId and role <> :role",
			nativeQuery = true)
	int setRole(@Param("roomId") String roomId, @Param("userId") String userId, @Param("role") String role);

	@Transactional
	@Modifying
	@Query(value = """
			update room_members set last_read_message_id = :messageId
			where room_id = :roomId and user_id = :userId
				and (last_read_message_id is null or last_read_message_id < :messageId)
			""", nativeQuery = true)
	int markRead(@Param("roomId") String roomId, @Param("userId") String userId, @Param("messageId") String messageId);

	@Transactional
	@Modifying
	@Query("delete from RoomMemberJpa m where m.roomId = :roomId and m.userId = :userId")
	int deleteMember(@Param("roomId") String roomId, @Param("userId") String userId);

	@Query("""
			select new org.example.chitchat.domain.room.RoomMember(u.id, u.username, u.displayName, m.joinedAt,
				m.lastReadMessageId, m.role)
			from RoomMemberJpa m join UserJpa u on u.id = m.userId
			where m.roomId = :roomId
			order by m.joinedAt
			""")
	List<RoomMember> findMembers(@Param("roomId") String roomId);

	@Query("""
			select new org.example.chitchat.domain.room.RoomMember(u.id, u.username, u.displayName, m.joinedAt,
				m.lastReadMessageId, m.role)
			from RoomMemberJpa m join UserJpa u on u.id = m.userId
			where m.roomId = :roomId and m.userId = :userId
			""")
	Optional<RoomMember> findMember(@Param("roomId") String roomId, @Param("userId") String userId);
}
