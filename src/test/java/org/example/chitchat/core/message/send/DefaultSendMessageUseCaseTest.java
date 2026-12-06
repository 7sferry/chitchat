package org.example.chitchat.core.message.send;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.chat.ChatEventType;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.BDDMockito.willThrow;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultSendMessageUseCaseTest{
	private static final AuthPrincipal OKI = new AuthPrincipal("01JOKI", "oki", "Oki");

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private SendMessagePresenter presenter;
	@InjectMocks
	private DefaultSendMessageUseCase useCase;
	@Captor
	private ArgumentCaptor<ChatEvent> eventCaptor;
	@Captor
	private ArgumentCaptor<SendMessageResponse> responseCaptor;

	@Test
	void givenAMember_whenSending_thenStoresThenPublishesTheMessage(){
		willReturn("01JMSG1").given(idGenerator).generateId();
		willReturn(true).given(messageGateway).saveIfAbsent(any(ChatMessage.class));

		useCase.execute(new SendMessageRequest(OKI, "r-futsal", "  jam 7 ya  ", "c-oki-1"), presenter);

		then(chatPublisher).should().publish(eventCaptor.capture());
		then(presenter).should().present(responseCaptor.capture());
		ChatMessage message = responseCaptor.getValue().message();
		softly.then(message.id()).isEqualTo("01JMSG1");
		softly.then(message.content()).isEqualTo("jam 7 ya");
		softly.then(message.senderDisplayName()).isEqualTo("Oki");
		softly.then(message.clientId()).isEqualTo("c-oki-1");
		softly.then(message.kind()).isEqualTo(MessageKind.TEXT);
		softly.then(eventCaptor.getValue().type()).isEqualTo(ChatEventType.MESSAGE);
		softly.then(eventCaptor.getValue().message()).isEqualTo(message);
	}

	@Test
	void givenAResentClientId_whenSending_thenReturnsTheStoredMessageWithoutPublishingAgain(){
		ChatMessage stored = new ChatMessage("01JMSG0", "r-futsal", "01JOKI", "oki", "Oki", "jam 7 ya",
				Instant.parse("2026-12-05T10:00:00Z"), "c-oki-1", MessageKind.TEXT);
		willReturn("01JMSG2").given(idGenerator).generateId();
		willReturn(false).given(messageGateway).saveIfAbsent(any(ChatMessage.class));
		willReturn(Optional.of(stored)).given(messageGateway).findByClientId("01JOKI", "c-oki-1");

		useCase.execute(new SendMessageRequest(OKI, "r-futsal", "jam 7 ya", "c-oki-1"), presenter);

		then(presenter).should().present(new SendMessageResponse(stored));
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenAConflictWithoutAStoredMessage_whenSending_thenReportsAConflict(){
		willReturn("01JMSG3").given(idGenerator).generateId();
		willReturn(false).given(messageGateway).saveIfAbsent(any(ChatMessage.class));
		willReturn(Optional.empty()).given(messageGateway).findByClientId("01JOKI", "c-oki-2");

		softly.thenThrownBy(() -> useCase.execute(new SendMessageRequest(OKI, "r-futsal", "halo", "c-oki-2"),
				presenter)).isInstanceOf(ConflictException.class);
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenANonMember_whenSending_thenRefuses(){
		AuthPrincipal penyusup = new AuthPrincipal("01JPENYUSUP", "penyusup", "Penyusup");
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-futsal", "01JPENYUSUP");

		softly.thenThrownBy(() -> useCase.execute(new SendMessageRequest(penyusup, "r-futsal", "halo", "c-p-1"),
				presenter)).isInstanceOf(NotFoundException.class);
		then(messageGateway).shouldHaveNoInteractions();
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenAnEmptyMessage_whenSending_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new SendMessageRequest(OKI, "r-futsal", "   ", "c-oki-3"),
				presenter)).isInstanceOf(InvalidInputException.class);
		then(roomMembership).shouldHaveNoInteractions();
	}

	@Test
	void givenAMissingOrMalformedClientId_whenSending_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new SendMessageRequest(OKI, "r-futsal", "halo", null),
				presenter)).isInstanceOf(InvalidInputException.class);
		softly.thenThrownBy(() -> useCase.execute(new SendMessageRequest(OKI, "r-futsal", "halo", "bukan id!"),
				presenter)).isInstanceOf(InvalidInputException.class);
		then(roomMembership).shouldHaveNoInteractions();
		then(messageGateway).shouldHaveNoInteractions();
	}
}
