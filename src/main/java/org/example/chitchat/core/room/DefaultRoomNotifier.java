package org.example.chitchat.core.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRoomNotifier implements RoomNotifier{
	private final RoomGateway roomGateway;
	private final MessageGateway messageGateway;
	private final ChatPublisher chatPublisher;
	private final IdGenerator idGenerator;

	@Override
	public void announceJoined(String roomId, RoomMember member){
		ChatMessage message = ChatMessage.membership(idGenerator.generateId(), roomId, member, MessageKind.JOINED,
				member.joinedAt());
		messageGateway.saveIfAbsent(message);
		chatPublisher.publish(ChatEvent.memberJoined(member, message));
	}

	@Override
	public void toModerators(String roomId, ChatEvent event){
		roomGateway.findMembers(roomId).stream()
				.filter(RoomMember::canModerate)
				.forEach(moderator -> chatPublisher.publishToUser(moderator.userId(), event));
	}
}
