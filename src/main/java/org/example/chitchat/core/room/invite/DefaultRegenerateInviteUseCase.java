package org.example.chitchat.core.room.invite;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.Room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRegenerateInviteUseCase implements RegenerateInviteUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final InviteCodeIssuer inviteCodeIssuer;

	@Override
	public void execute(RegenerateInviteRequest request, RegenerateInvitePresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(!room.isOwnedBy(request.userId())){
			throw new ForbiddenException("Only the room owner can manage the invite link");
		}
		Room updated = roomGateway.save(room.withInviteCode(inviteCodeIssuer.issue()));
		presenter.present(RoomView.of(updated, request.userId()));
	}
}
