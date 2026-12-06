package org.example.chitchat.gateway.room;

import org.example.chitchat.domain.room.JoinRequest;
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

public interface JoinRequestJpaRepository extends JpaRepository<JoinRequestJpa, String>{
	String VIEW = """
			select new org.example.chitchat.domain.room.JoinRequest(j.id, r.id, r.name, u.id, u.username, u.displayName,
				j.requestedAt)
			from JoinRequestJpa j join RoomJpa r on r.id = j.roomId join UserJpa u on u.id = j.userId
			where r.deletedAt is null
			""";

	@Transactional
	@Modifying
	@Query(value = """
			insert into join_requests (id, room_id, user_id, requested_at)
			values (:id, :roomId, :userId, :requestedAt)
			on conflict (room_id, user_id) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("id") String id, @Param("roomId") String roomId, @Param("userId") String userId,
	                   @Param("requestedAt") Instant requestedAt);

	@Query(VIEW + " and j.id = :id")
	Optional<JoinRequest> findView(@Param("id") String id);

	@Query(VIEW + " and j.roomId = :roomId and j.userId = :userId")
	Optional<JoinRequest> findView(@Param("roomId") String roomId, @Param("userId") String userId);

	@Query(VIEW + " and j.roomId = :roomId order by j.requestedAt")
	List<JoinRequest> findByRoom(@Param("roomId") String roomId);

	@Query(VIEW + " and j.userId = :userId order by j.requestedAt desc")
	List<JoinRequest> findByUser(@Param("userId") String userId);

	@Transactional
	@Modifying
	@Query("delete from JoinRequestJpa j where j.id = :id")
	int deleteRequest(@Param("id") String id);
}
