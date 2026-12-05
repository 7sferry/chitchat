package org.example.chitchat.core.message.read;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultMarkReadUseCase implements MarkReadUseCase{
	private final MessageGateway messageGateway;
	private final RoomGateway roomGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;

	@Override
	public void execute(MarkReadRequest request, MarkReadPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		if(request.messageId() == null || request.messageId().isBlank()){
			throw new InvalidInputException("Message id is required");
		}
		if(!messageGateway.existsInRoom(request.roomId(), request.messageId())){
			throw new NotFoundException("Message not found");
		}
		if(roomGateway.markRead(request.roomId(), request.userId(), request.messageId())){
			chatPublisher.publish(ChatEvent.read(request.roomId(), request.userId(), request.messageId()));
		}
		presenter.present();
	}
}
