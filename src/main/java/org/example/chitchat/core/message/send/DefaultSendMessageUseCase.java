package org.example.chitchat.core.message.send;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.ClientMessageId;
import org.example.chitchat.domain.message.MessageContent;
import org.example.chitchat.domain.message.MessageKind;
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
		ClientMessageId clientId = new ClientMessageId(request.clientId());
		roomMembership.requireMember(request.roomId(), sender.userId());
		ChatMessage message = new ChatMessage(idGenerator.generateId(), request.roomId(), sender.userId(),
				sender.username(), sender.displayName(), content.value(), Instant.now().truncatedTo(ChronoUnit.MILLIS),
				clientId.value(), MessageKind.TEXT);
		if(!messageGateway.saveIfAbsent(message)){
			ChatMessage stored = messageGateway.findByClientId(sender.userId(), clientId.value())
					.orElseThrow(() -> new ConflictException("Message could not be stored, try again"));
			presenter.present(new SendMessageResponse(stored));
			return;
		}
		chatPublisher.publish(ChatEvent.messageSent(message));
		presenter.present(new SendMessageResponse(message));
	}
}
