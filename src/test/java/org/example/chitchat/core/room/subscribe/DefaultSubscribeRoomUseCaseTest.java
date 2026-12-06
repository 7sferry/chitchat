package org.example.chitchat.core.room.subscribe;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomMembership;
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
class DefaultSubscribeRoomUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private SubscribeRoomPresenter presenter;
	@InjectMocks
	private DefaultSubscribeRoomUseCase useCase;

	@Test
	void givenAMember_whenSubscribing_thenIsSubscribed(){
		useCase.execute(new SubscribeRoomRequest("01JTIKA", "r-masak"), presenter);

		then(presenter).should().present("r-masak");
	}

	@Test
	void givenANonMember_whenSubscribing_thenRefuses(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-masak", "01JASING");

		softly.thenThrownBy(() -> useCase.execute(new SubscribeRoomRequest("01JASING", "r-masak"), presenter))
				.isInstanceOf(NotFoundException.class);
		then(presenter).shouldHaveNoInteractions();
	}
}
