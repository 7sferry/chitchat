package org.example.chitchat.core.room.leave;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultLeaveRoomUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@InjectMocks
	private DefaultLeaveRoomUseCase useCase;

	@Test
	void removesTheMemberThenForgetsAndAnnounces(){
		LeaveRoomPresenter presenter = mock(LeaveRoomPresenter.class);
		given(roomGateway.findById("r-gym")).willReturn(Optional.of(new Room("r-gym", "Gym", "01JCOACH", "GYMGYMGYM2", Instant.now())));

		useCase.execute(new LeaveRoomRequest("01JBAYU", "r-gym"), presenter);

		InOrder order = inOrder(roomGateway, roomMembership, chatPublisher, presenter);
		order.verify(roomGateway).removeMember("r-gym", "01JBAYU");
		order.verify(roomMembership).forget("r-gym", "01JBAYU");
		order.verify(chatPublisher).publish(ChatEvent.memberLeft("r-gym", "01JBAYU"));
		order.verify(presenter).present();
	}

	@Test
	void theOwnerCannotLeave(){
		given(roomGateway.findById("r-gym")).willReturn(Optional.of(new Room("r-gym", "Gym", "01JCOACH", "GYMGYMGYM2", Instant.now())));

		assertThatThrownBy(() -> useCase.execute(new LeaveRoomRequest("01JCOACH", "r-gym"), mock(LeaveRoomPresenter.class)))
				.isInstanceOf(ConflictException.class);
		then(roomGateway).should(never()).removeMember(anyString(), anyString());
	}
}
