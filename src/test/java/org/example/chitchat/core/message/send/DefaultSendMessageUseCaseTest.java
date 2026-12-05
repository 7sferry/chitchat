package org.example.chitchat.core.message.send;

import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.chat.ChatEventType;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultSendMessageUseCaseTest{
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private IdGenerator idGenerator;
	@InjectMocks
	private DefaultSendMessageUseCase useCase;
	@Captor
	private ArgumentCaptor<ChatEvent> eventCaptor;
	@Captor
	private ArgumentCaptor<SendMessageResponse> responseCaptor;

	@Test
	void storesThenPublishesTheMessage(){
		SendMessagePresenter presenter = mock(SendMessagePresenter.class);
		AuthPrincipal oki = new AuthPrincipal("01JOKI", "oki", "Oki");
		given(idGenerator.generateId()).willReturn("01JMSG1");
		given(messageGateway.save(any(ChatMessage.class))).willAnswer(invocation -> invocation.getArgument(0));

		useCase.execute(new SendMessageRequest(oki, "r-futsal", "  jam 7 ya  "), presenter);

		then(chatPublisher).should().publish(eventCaptor.capture());
		then(presenter).should().present(responseCaptor.capture());
		thenSoftly(softly -> {
			ChatMessage message = responseCaptor.getValue().message();
			softly.then(message.id()).isEqualTo("01JMSG1");
			softly.then(message.content()).isEqualTo("jam 7 ya");
			softly.then(message.senderDisplayName()).isEqualTo("Oki");
			softly.then(eventCaptor.getValue().type()).isEqualTo(ChatEventType.MESSAGE);
			softly.then(eventCaptor.getValue().message()).isEqualTo(message);
		});
	}

	@Test
	void refusesANonMember(){
		AuthPrincipal penyusup = new AuthPrincipal("01JPENYUSUP", "penyusup", "Penyusup");
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-futsal", "01JPENYUSUP");

		assertThatThrownBy(() -> useCase.execute(new SendMessageRequest(penyusup, "r-futsal", "halo"),
				mock(SendMessagePresenter.class))).isInstanceOf(NotFoundException.class);
		then(messageGateway).shouldHaveNoInteractions();
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void rejectsAnEmptyMessage(){
		AuthPrincipal oki = new AuthPrincipal("01JOKI", "oki", "Oki");

		assertThatThrownBy(() -> useCase.execute(new SendMessageRequest(oki, "r-futsal", "   "),
				mock(SendMessagePresenter.class))).isInstanceOf(InvalidInputException.class);
		then(roomMembership).shouldHaveNoInteractions();
	}
}
