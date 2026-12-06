package org.example.chitchat.core.room.request;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultResolveJoinRequestUseCase implements ResolveJoinRequestUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final RoomNotifier roomNotifier;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(ResolveJoinRequestRequest request, ResolveJoinRequestPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		if(!roomGateway.findMember(request.roomId(), request.userId()).map(RoomMember::canModerate).orElse(false)){
			throw new ForbiddenException("Only admins can approve or reject join requests");
		}
		JoinRequest joinRequest = roomGateway.findJoinRequest(request.requestId())
				.filter(found -> found.roomId().equals(request.roomId()))
				.orElseThrow(() -> new NotFoundException("Join request not found"));
		if(!roomGateway.removeJoinRequest(joinRequest.id())){
			throw new NotFoundException("Join request not found");
		}
		if(request.approve()){
			if(roomGateway.addMember(joinRequest.roomId(), joinRequest.userId(), Instant.now().truncatedTo(ChronoUnit.MILLIS),
					MemberRole.MEMBER)){
				roomGateway.findMember(joinRequest.roomId(), joinRequest.userId())
						.ifPresent(member -> roomNotifier.announceJoined(joinRequest.roomId(), member));
			}
			chatPublisher.publishToUser(joinRequest.userId(), ChatEvent.joinApproved(joinRequest));
		} else{
			chatPublisher.publishToUser(joinRequest.userId(), ChatEvent.joinRejected(joinRequest));
		}
		roomNotifier.toModerators(joinRequest.roomId(), ChatEvent.joinRequestClosed(joinRequest));
		presenter.present();
	}
}
