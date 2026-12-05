package org.example.chitchat.gateway.message;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.domain.message.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class JpaMessageGateway implements MessageGateway{
	private final MessageJpaRepository repository;

	@Override
	public ChatMessage save(ChatMessage message){
		MessageJpa entity = new MessageJpa();
		entity.setId(message.id());
		entity.setRoomId(message.roomId());
		entity.setSenderId(message.senderId());
		entity.setContent(message.content());
		entity.setCreatedAt(message.createdAt());
		repository.save(entity);
		return message;
	}

	@Override
	public List<ChatMessage> findLatest(String roomId, int limit){
		return repository.findLatest(roomId, Limit.of(limit));
	}

	@Override
	public List<ChatMessage> findBefore(String roomId, String beforeId, int limit){
		return repository.findBefore(roomId, beforeId, Limit.of(limit));
	}
}
