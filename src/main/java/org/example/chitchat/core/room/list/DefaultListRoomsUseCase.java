package org.example.chitchat.core.room.list;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.InvalidInputException;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultListRoomsUseCase implements ListRoomsUseCase{
	private final RoomGateway roomGateway;

	@Override
	public void execute(ListRoomsRequest request, ListRoomsPresenter presenter){
		if(request == null || request.userId() == null){
			throw new InvalidInputException("User is required");
		}
		List<RoomView> rooms = roomGateway.findByMember(request.userId()).stream()
				.map(memberRoom -> RoomView.of(memberRoom.room(), memberRoom.role()))
				.toList();
		presenter.present(new ListRoomsResponse(rooms));
	}
}
