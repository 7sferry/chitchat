package org.example.chitchat.core.room.request;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.domain.common.exception.InvalidInputException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultListMyJoinRequestsUseCase implements ListMyJoinRequestsUseCase{
	private final RoomGateway roomGateway;

	@Override
	public void execute(ListMyJoinRequestsRequest request, ListJoinRequestsPresenter presenter){
		if(request == null || request.userId() == null){
			throw new InvalidInputException("User is required");
		}
		presenter.present(new JoinRequestsResponse(roomGateway.findJoinRequestsOf(request.userId())));
	}
}
