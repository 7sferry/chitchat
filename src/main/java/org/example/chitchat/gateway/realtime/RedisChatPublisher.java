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
		if(TransactionSynchronizationManager.isSynchronizationActive()){
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
				@Override
				public void afterCommit(){
					send(event);
				}
			});
			return;
		}
		send(event);
	}

	private void send(ChatEvent event){
		try{
			redisTemplate.convertAndSend(ChatChannel.of(event.roomId()), objectMapper.writeValueAsString(event));
		} catch(RuntimeException e){
			log.warn("failed to publish {} for room {}", event.type(), event.roomId(), e);
		}
	}
}
