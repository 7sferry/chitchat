package org.example.chitchat.core.tools;

import org.example.chitchat.domain.chat.ChatEvent;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface ChatPublisher{
	void publish(ChatEvent event);

	void publishToUser(String userId, ChatEvent event);
}
