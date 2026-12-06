package org.example.chitchat.core.room.request;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultListJoinRequestsUseCase implements ListJoinRequestsUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;

	@Override
	public void execute(ListJoinRequestsRequest request, ListJoinRequestsPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		if(!roomGateway.findMember(request.roomId(), request.userId()).map(RoomMember::canModerate).orElse(false)){
			throw new ForbiddenException("Only admins can see join requests");
		}
		presenter.present(new JoinRequestsResponse(roomGateway.findJoinRequests(request.roomId())));
	}
}
