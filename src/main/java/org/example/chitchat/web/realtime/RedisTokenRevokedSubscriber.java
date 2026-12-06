package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class RedisTokenRevokedSubscriber implements MessageListener{
	private final ChatSessionRegistry registry;

	@Override
	public void onMessage(@NonNull Message message, byte[] pattern){
		registry.closeRevoked(new String(message.getBody(), StandardCharsets.UTF_8));
	}
}
