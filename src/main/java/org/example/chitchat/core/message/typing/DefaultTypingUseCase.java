package org.example.chitchat.core.message.typing;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.NotFoundException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultTypingUseCase implements TypingUseCase{
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(TypingRequest request, TypingPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		chatPublisher.publish(ChatEvent.typing(request.roomId(), request.userId()));
		presenter.present();
	}
}
