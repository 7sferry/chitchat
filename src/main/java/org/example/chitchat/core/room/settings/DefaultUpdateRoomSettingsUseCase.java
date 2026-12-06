package org.example.chitchat.core.room.settings;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultUpdateRoomSettingsUseCase implements UpdateRoomSettingsUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(UpdateRoomSettingsRequest request, UpdateRoomSettingsPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(!room.isOwnedBy(request.userId())){
			throw new ForbiddenException("Only the super admin can change the room settings");
		}
		if(request.joinApproval() == null){
			throw new InvalidInputException("joinApproval is required");
		}
		if(room.joinApproval() != request.joinApproval()){
			room = roomGateway.save(room.withJoinApproval(request.joinApproval()));
			chatPublisher.publish(ChatEvent.roomUpdated(room.id(), room.joinApproval()));
		}
		presenter.present(RoomView.of(room, MemberRole.SUPER_ADMIN));
	}
}
