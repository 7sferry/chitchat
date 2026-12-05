package org.example.chitchat.core.message.typing;

import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultTypingUseCaseTest{
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@InjectMocks
	private DefaultTypingUseCase useCase;

	@Test
	void broadcastsThatAMemberIsTyping(){
		TypingPresenter presenter = mock(TypingPresenter.class);

		useCase.execute(new TypingRequest("01JWATI", "r-arisan"), presenter);

		then(chatPublisher).should().publish(ChatEvent.typing("r-arisan", "01JWATI"));
		then(presenter).should().present();
	}

	@Test
	void aNonMemberCannotTypeIntoARoom(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-arisan", "01JORANGLAIN");

		assertThatThrownBy(() -> useCase.execute(new TypingRequest("01JORANGLAIN", "r-arisan"), mock(TypingPresenter.class)))
				.isInstanceOf(NotFoundException.class);
		then(chatPublisher).shouldHaveNoInteractions();
	}
}
