package org.example.chitchat.core.room.delete;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultDeleteRoomUseCase implements DeleteRoomUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(DeleteRoomRequest request, DeleteRoomPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(!room.isOwnedBy(request.userId())){
			throw new ForbiddenException("Only the super admin can delete the room");
		}
		List<RoomMember> members = roomGateway.findMembers(room.id());
		roomGateway.save(room.delete(Instant.now().truncatedTo(ChronoUnit.MILLIS)));
		members.forEach(member -> roomMembership.forget(room.id(), member.userId()));
		chatPublisher.publish(ChatEvent.roomDeleted(room.id()));
		presenter.present();
	}
}
