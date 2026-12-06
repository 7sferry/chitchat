package org.example.chitchat.gateway.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Slf4j
@RequiredArgsConstructor
public class RedisChatPublisher implements ChatPublisher{
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	@Override
	public void publish(ChatEvent event){
		afterCommit(ChatChannel.of(event.roomId()), event);
	}

	@Override
	public void publishToUser(String userId, ChatEvent event){
		afterCommit(ChatChannel.ofUser(userId), event);
	}

	private void afterCommit(String channel, ChatEvent event){
		if(TransactionSynchronizationManager.isSynchronizationActive()){
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
				@Override
				public void afterCommit(){
					send(channel, event);
				}
			});
			return;
		}
		send(channel, event);
	}

	private void send(String channel, ChatEvent event){
		try{
			redisTemplate.convertAndSend(channel, objectMapper.writeValueAsString(event));
		} catch(RuntimeException e){
			log.warn("failed to publish {} on {}", event.type(), channel, e);
		}
	}
}
