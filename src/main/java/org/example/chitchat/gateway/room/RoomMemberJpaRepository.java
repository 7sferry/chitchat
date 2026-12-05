package org.example.chitchat.gateway.room;

import org.example.chitchat.domain.room.RoomMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomMemberJpaRepository extends JpaRepository<RoomMemberJpa, String>{
	boolean existsByRoomIdAndUserId(String roomId, String userId);

	@Transactional
	@Modifying
	@Query("delete from RoomMemberJpa m where m.roomId = :roomId and m.userId = :userId")
	int deleteMember(@Param("roomId") String roomId, @Param("userId") String userId);

	@Query("""
			select new org.example.chitchat.domain.room.RoomMember(u.id, u.username, u.displayName, m.joinedAt)
			from RoomMemberJpa m join UserJpa u on u.id = m.userId
			where m.roomId = :roomId
			order by m.joinedAt
			""")
	List<RoomMember> findMembers(@Param("roomId") String roomId);

	@Query("""
			select new org.example.chitchat.domain.room.RoomMember(u.id, u.username, u.displayName, m.joinedAt)
			from RoomMemberJpa m join UserJpa u on u.id = m.userId
			where m.roomId = :roomId and m.userId = :userId
			""")
	Optional<RoomMember> findMember(@Param("roomId") String roomId, @Param("userId") String userId);
}
