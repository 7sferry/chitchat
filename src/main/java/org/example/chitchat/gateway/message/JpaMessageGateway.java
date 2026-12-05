package org.example.chitchat.gateway.message;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.domain.message.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class JpaMessageGateway implements MessageGateway{
	private final MessageJpaRepository repository;

	@Override
	@Transactional
	public boolean saveIfAbsent(ChatMessage message){
		return repository.insertIfAbsent(message.id(), message.roomId(), message.senderId(), message.content(),
				message.clientId(), message.kind().name(), message.createdAt()) == 1;
	}

	@Override
	public boolean existsInRoom(String roomId, String messageId){
		return repository.existsByIdAndRoomId(messageId, roomId);
	}

	@Override
	public Optional<ChatMessage> findByClientId(String senderId, String clientId){
		return repository.findByClientId(senderId, clientId);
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
