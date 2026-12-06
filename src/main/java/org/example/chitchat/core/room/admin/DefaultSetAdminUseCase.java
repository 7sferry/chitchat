package org.example.chitchat.core.room.admin;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultSetAdminUseCase implements SetAdminUseCase{
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(SetAdminRequest request, SetAdminPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		Room room = roomGateway.findById(request.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if(!room.isOwnedBy(request.userId())){
			throw new ForbiddenException("Only the super admin can appoint or remove admins");
		}
		RoomMember target = roomGateway.findMember(room.id(), request.targetUserId())
				.orElseThrow(() -> new NotFoundException("Member not found"));
		if(target.role() == MemberRole.SUPER_ADMIN){
			throw new ConflictException("The super admin's role can't be changed");
		}
		RoomMember updated = target.withRole(request.admin() ? MemberRole.ADMIN : MemberRole.MEMBER);
		if(roomGateway.setRole(room.id(), target.userId(), updated.role())){
			chatPublisher.publish(ChatEvent.roleChanged(room.id(), updated));
		}
		presenter.present(updated);
	}
}
