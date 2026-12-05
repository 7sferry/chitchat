package org.example.chitchat.gateway.message;

import org.example.chitchat.domain.message.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface MessageJpaRepository extends JpaRepository<MessageJpa, String>{

	@Query("""
			select new org.example.chitchat.domain.message.ChatMessage(m.id, m.roomId, m.senderId, u.username,
				u.displayName, m.content, m.createdAt)
			from MessageJpa m join UserJpa u on u.id = m.senderId
			where m.roomId = :roomId
			order by m.id desc
			""")
	List<ChatMessage> findLatest(@Param("roomId") String roomId, Limit limit);

	@Query("""
			select new org.example.chitchat.domain.message.ChatMessage(m.id, m.roomId, m.senderId, u.username,
				u.displayName, m.content, m.createdAt)
			from MessageJpa m join UserJpa u on u.id = m.senderId
			where m.roomId = :roomId and m.id < :beforeId
			order by m.id desc
			""")
	List<ChatMessage> findBefore(@Param("roomId") String roomId, @Param("beforeId") String beforeId, Limit limit);
}
