package org.example.chitchat.core.room.join;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.InviteCode;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultJoinRoomUseCase implements JoinRoomUseCase{
	private final RoomGateway roomGateway;
	private final RoomNotifier roomNotifier;
	private final IdGenerator idGenerator;

	@Override
	public void execute(JoinRoomRequest request, JoinRoomPresenter presenter){
		if(request == null || request.userId() == null){
			throw new InvalidInputException("Request body is required");
		}
		InviteCode inviteCode = new InviteCode(request.inviteCode());
		Room room = roomGateway.findByInviteCode(inviteCode.value())
				.orElseThrow(() -> new NotFoundException("Invite link is invalid or has been revoked"));
		Optional<RoomMember> existing = roomGateway.findMember(room.id(), request.userId());
		if(existing.isPresent()){
			presenter.present(JoinRoomResponse.joined(RoomView.of(room, existing.get().role())));
			return;
		}
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		if(room.joinApproval()){
			boolean created = roomGateway.addJoinRequest(idGenerator.generateId(), room.id(), request.userId(), now);
			JoinRequest joinRequest = roomGateway.findJoinRequest(room.id(), request.userId())
					.orElseThrow(() -> new NotFoundException("Room not found"));
			if(created){
				roomNotifier.toModerators(room.id(), ChatEvent.joinRequested(joinRequest));
			}
			presenter.present(JoinRoomResponse.pending(joinRequest));
			return;
		}
		if(roomGateway.addMember(room.id(), request.userId(), now, MemberRole.MEMBER)){
			roomGateway.findMember(room.id(), request.userId())
					.ifPresent(member -> roomNotifier.announceJoined(room.id(), member));
		}
		roomGateway.findJoinRequest(room.id(), request.userId())
				.filter(stale -> roomGateway.removeJoinRequest(stale.id()))
				.ifPresent(stale -> roomNotifier.toModerators(room.id(), ChatEvent.joinRequestClosed(stale)));
		presenter.present(JoinRoomResponse.joined(RoomView.of(room, MemberRole.MEMBER)));
	}
}
