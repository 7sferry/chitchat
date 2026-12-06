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
	Optional<RoomJpa> findByIdAndDeletedAtIsNull(String id);

	Optional<RoomJpa> findByInviteCodeAndDeletedAtIsNull(String inviteCode);

	boolean existsByInviteCode(String inviteCode);

	@Query("""
			select r, m.role from RoomJpa r join RoomMemberJpa m on m.roomId = r.id
			where m.userId = :userId and r.deletedAt is null
			order by r.createdAt desc
			""")
	List<Object[]> findByMember(@Param("userId") String userId);
}
