package org.example.chitchat.core.room.subscribe;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.NotFoundException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultSubscribeRoomUseCase implements SubscribeRoomUseCase{
	private final RoomMembership roomMembership;

	@Override
	public void execute(SubscribeRoomRequest request, SubscribeRoomPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		presenter.present(request.roomId());
	}
}
