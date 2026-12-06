package org.example.chitchat.core.room.create;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomName;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultCreateRoomUseCase implements CreateRoomUseCase{
	private final RoomGateway roomGateway;
	private final InviteCodeIssuer inviteCodeIssuer;
	private final IdGenerator idGenerator;

	@Override
	public void execute(CreateRoomRequest request, CreateRoomPresenter presenter){
		if(request == null || request.userId() == null){
			throw new InvalidInputException("Request body is required");
		}
		RoomName name = new RoomName(request.name());
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		Room room = roomGateway.save(Room.create(idGenerator.generateId(), name, request.userId(),
				inviteCodeIssuer.issue(), now));
		roomGateway.addMember(room.id(), request.userId(), now, MemberRole.SUPER_ADMIN);
		presenter.present(RoomView.of(room, MemberRole.SUPER_ADMIN));
	}
}
