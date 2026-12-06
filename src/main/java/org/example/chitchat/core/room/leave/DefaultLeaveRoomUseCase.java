package org.example.chitchat.core.room.leave;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultLeaveRoomUseCase implements LeaveRoomUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final MessageGateway messageGateway;
	private final ChatPublisher chatPublisher;
	private final IdGenerator idGenerator;

	@Override
	public void execute(LeaveRoomRequest request, LeaveRoomPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(room.isOwnedBy(request.userId())){
			throw new ConflictException("The super admin cannot leave the room");
		}
		RoomMember member = roomGateway.findMember(room.id(), request.userId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		roomGateway.removeMember(room.id(), request.userId());
		roomMembership.forget(room.id(), request.userId());
		ChatMessage message = ChatMessage.membership(idGenerator.generateId(), room.id(), member, MessageKind.LEFT,
				Instant.now().truncatedTo(ChronoUnit.MILLIS));
		messageGateway.saveIfAbsent(message);
		chatPublisher.publish(ChatEvent.memberLeft(message));
		presenter.present();
	}
}
