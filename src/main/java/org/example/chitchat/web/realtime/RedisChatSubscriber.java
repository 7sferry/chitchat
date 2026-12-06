package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.gateway.realtime.ChatChannel;
import org.jspecify.annotations.NonNull;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisChatSubscriber implements MessageListener{
	private final ChatSessionRegistry registry;
	private final ObjectMapper objectMapper;

	@Override
	public void onMessage(@NonNull Message message, byte[] pattern){
		try{
			ChatEvent event = objectMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ChatEvent.class);
			String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
			if(channel.startsWith(ChatChannel.USER_PREFIX)){
				registry.dispatchToUser(channel.substring(ChatChannel.USER_PREFIX.length()), event);
				return;
			}
			registry.dispatch(event);
		} catch(RuntimeException e){
			log.warn("dropped malformed chat event", e);
		}
	}
}
