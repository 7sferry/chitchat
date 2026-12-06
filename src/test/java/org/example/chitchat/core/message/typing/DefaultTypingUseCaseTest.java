package org.example.chitchat.core.message.typing;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultTypingUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private TypingPresenter presenter;
	@InjectMocks
	private DefaultTypingUseCase useCase;

	@Test
	void givenAMember_whenTyping_thenBroadcastsIt(){
		useCase.execute(new TypingRequest("01JWATI", "r-arisan"), presenter);

		then(chatPublisher).should().publish(ChatEvent.typing("r-arisan", "01JWATI"));
		then(presenter).should().present();
	}

	@Test
	void givenANonMember_whenTyping_thenRefuses(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-arisan", "01JORANGLAIN");

		softly.thenThrownBy(() -> useCase.execute(new TypingRequest("01JORANGLAIN", "r-arisan"), presenter))
				.isInstanceOf(NotFoundException.class);
		then(chatPublisher).shouldHaveNoInteractions();
	}
}
