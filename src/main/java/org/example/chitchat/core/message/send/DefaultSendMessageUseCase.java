package org.example.chitchat.core.message.send;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageContent;
import org.example.chitchat.domain.session.AuthPrincipal;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultSendMessageUseCase implements SendMessageUseCase{
	private final MessageGateway messageGateway;
	private final RoomMembership roomMembership;
	private final ChatPublisher chatPublisher;
	private final IdGenerator idGenerator;

	@Override
	public void execute(SendMessageRequest request, SendMessagePresenter presenter){
		if(request == null || request.sender() == null){
			throw new UnauthorizedException("Authentication is required");
		}
		AuthPrincipal sender = request.sender();
		MessageContent content = new MessageContent(request.content());
		roomMembership.requireMember(request.roomId(), sender.userId());
		ChatMessage message = messageGateway.save(new ChatMessage(idGenerator.generateId(), request.roomId(),
				sender.userId(), sender.username(), sender.displayName(), content.value(),
				Instant.now().truncatedTo(ChronoUnit.MILLIS)));
		chatPublisher.publish(ChatEvent.messageSent(message));
		presenter.present(new SendMessageResponse(message));
	}
}
