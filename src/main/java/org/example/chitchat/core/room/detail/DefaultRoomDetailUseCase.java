package org.example.chitchat.core.room.detail;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

import java.util.List;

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
		List<RoomMember> members = roomGateway.findMembers(room.id());
		MemberRole role = members.stream()
				.filter(member -> member.userId().equals(request.userId()))
				.map(RoomMember::role)
				.findFirst()
				.orElseThrow(() -> new NotFoundException("Room not found"));
		presenter.present(new RoomDetailResponse(RoomView.of(room, role), members));
	}
}
