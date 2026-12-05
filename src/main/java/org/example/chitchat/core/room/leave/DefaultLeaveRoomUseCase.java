package org.example.chitchat.core.room.leave;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.Room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultLeaveRoomUseCase implements LeaveRoomUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(LeaveRoomRequest request, LeaveRoomPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(room.isOwnedBy(request.userId())){
			throw new ConflictException("The owner cannot leave the room");
		}
		roomGateway.removeMember(room.id(), request.userId());
		roomMembership.forget(room.id(), request.userId());
		chatPublisher.publish(ChatEvent.memberLeft(room.id(), request.userId()));
		presenter.present();
	}
}
