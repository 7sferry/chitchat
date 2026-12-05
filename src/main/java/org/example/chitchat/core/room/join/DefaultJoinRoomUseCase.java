package org.example.chitchat.core.room.join;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.InviteCode;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultJoinRoomUseCase implements JoinRoomUseCase{
	private final RoomGateway roomGateway;
	private final MessageGateway messageGateway;
	private final ChatPublisher chatPublisher;
	private final IdGenerator idGenerator;

	@Override
	public void execute(JoinRoomRequest request, JoinRoomPresenter presenter){
		if(request == null || request.userId() == null){
			throw new InvalidInputException("Request body is required");
		}
		InviteCode inviteCode = new InviteCode(request.inviteCode());
		Room room = roomGateway.findByInviteCode(inviteCode.value())
				.orElseThrow(() -> new NotFoundException("Invite link is invalid or has been revoked"));
		if(!roomGateway.isMember(room.id(), request.userId())
				&& roomGateway.addMember(room.id(), request.userId(), Instant.now().truncatedTo(ChronoUnit.MILLIS))){
			roomGateway.findMember(room.id(), request.userId()).ifPresent(member -> announce(room.id(), member));
		}
		presenter.present(RoomView.of(room, request.userId()));
	}

	private void announce(String roomId, RoomMember member){
		ChatMessage message = ChatMessage.membership(idGenerator.generateId(), roomId, member, MessageKind.JOINED,
				member.joinedAt());
		messageGateway.saveIfAbsent(message);
		chatPublisher.publish(ChatEvent.memberJoined(member, message));
	}
}
