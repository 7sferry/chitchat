package org.example.chitchat.core.room.detail;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.Room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRoomDetailUseCase implements RoomDetailUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;

	@Override
	public void execute(RoomDetailRequest request, RoomDetailPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		presenter.present(new RoomDetailResponse(RoomView.of(room, request.userId()),
				roomGateway.findMembers(room.id())));
	}
}
