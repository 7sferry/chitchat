package org.example.chitchat.core.message;

import org.example.chitchat.domain.message.ChatMessage;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface MessageGateway{
	ChatMessage save(ChatMessage message);

	List<ChatMessage> findLatest(String roomId, int limit);

	List<ChatMessage> findBefore(String roomId, String beforeId, int limit);
}
