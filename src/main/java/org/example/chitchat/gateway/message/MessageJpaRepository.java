package org.example.chitchat.gateway.message;

import org.example.chitchat.domain.message.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface MessageJpaRepository extends JpaRepository<MessageJpa, String>{
	@Modifying
	@Query(value = """
			insert into messages (id, room_id, sender_id, content, client_id, kind, created_at)
			values (:id, :roomId, :senderId, :content, :clientId, :kind, :createdAt)
			on conflict (sender_id, client_id) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("id") String id, @Param("roomId") String roomId, @Param("senderId") String senderId,
	                   @Param("content") String content, @Param("clientId") String clientId,
	                   @Param("kind") String kind, @Param("createdAt") Instant createdAt);

	boolean existsByIdAndRoomId(String id, String roomId);

	@Query("""
			select new org.example.chitchat.domain.message.ChatMessage(m.id, m.roomId, m.senderId, u.username,
				u.displayName, m.content, m.createdAt, m.clientId, m.kind)
			from MessageJpa m join UserJpa u on u.id = m.senderId
			where m.roomId = :roomId
			order by m.id desc
			""")
	List<ChatMessage> findLatest(@Param("roomId") String roomId, Limit limit);

	@Query("""
			select new org.example.chitchat.domain.message.ChatMessage(m.id, m.roomId, m.senderId, u.username,
				u.displayName, m.content, m.createdAt, m.clientId, m.kind)
			from MessageJpa m join UserJpa u on u.id = m.senderId
			where m.roomId = :roomId and m.id < :beforeId
			order by m.id desc
			""")
	List<ChatMessage> findBefore(@Param("roomId") String roomId, @Param("beforeId") String beforeId, Limit limit);

	@Query("""
			select new org.example.chitchat.domain.message.ChatMessage(m.id, m.roomId, m.senderId, u.username,
				u.displayName, m.content, m.createdAt, m.clientId, m.kind)
			from MessageJpa m join UserJpa u on u.id = m.senderId
			where m.senderId = :senderId and m.clientId = :clientId
			""")
	Optional<ChatMessage> findByClientId(@Param("senderId") String senderId, @Param("clientId") String clientId);
}
