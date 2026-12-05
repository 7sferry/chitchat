package org.example.chitchat.core.message;

import org.example.chitchat.domain.message.ChatMessage;

import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface MessageGateway{
	boolean saveIfAbsent(ChatMessage message);

	Optional<ChatMessage> findByClientId(String senderId, String clientId);

	boolean existsInRoom(String roomId, String messageId);

	List<ChatMessage> findLatest(String roomId, int limit);

	List<ChatMessage> findBefore(String roomId, String beforeId, int limit);
}
