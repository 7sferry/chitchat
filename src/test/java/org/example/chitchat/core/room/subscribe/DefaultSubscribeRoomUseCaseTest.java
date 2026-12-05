package org.example.chitchat.core.room.subscribe;

import org.example.chitchat.core.room.RoomMembership;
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
class DefaultSubscribeRoomUseCaseTest{
	@Mock
	private RoomMembership roomMembership;
	@InjectMocks
	private DefaultSubscribeRoomUseCase useCase;

	@Test
	void subscribesAMember(){
		SubscribeRoomPresenter presenter = mock(SubscribeRoomPresenter.class);

		useCase.execute(new SubscribeRoomRequest("01JTIKA", "r-masak"), presenter);

		then(presenter).should().present("r-masak");
	}

	@Test
	void refusesANonMember(){
		SubscribeRoomPresenter presenter = mock(SubscribeRoomPresenter.class);
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-masak", "01JASING");

		assertThatThrownBy(() -> useCase.execute(new SubscribeRoomRequest("01JASING", "r-masak"), presenter))
				.isInstanceOf(NotFoundException.class);
		then(presenter).shouldHaveNoInteractions();
	}
}
