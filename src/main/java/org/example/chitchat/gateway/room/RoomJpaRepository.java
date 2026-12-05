package org.example.chitchat.gateway.room;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomJpaRepository extends JpaRepository<RoomJpa, String>{
	Optional<RoomJpa> findByInviteCode(String inviteCode);

	boolean existsByInviteCode(String inviteCode);

	@Query("""
			select r from RoomJpa r
			where r.id in (select m.roomId from RoomMemberJpa m where m.userId = :userId)
			order by r.createdAt desc
			""")
	List<RoomJpa> findByMember(@Param("userId") String userId);
}
