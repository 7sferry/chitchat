package org.example.chitchat.core.room.create;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.room.InviteCode;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultCreateRoomUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private InviteCodeIssuer inviteCodeIssuer;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private CreateRoomPresenter presenter;
	@InjectMocks
	private DefaultCreateRoomUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomView> viewCaptor;

	@Test
	void givenAName_whenCreatingARoom_thenTheCreatorJoinsAsSuperAdmin(){
		willReturn("01JROOMNGOPI").given(idGenerator).generateId();
		willReturn(new InviteCode("ABCDE12345")).given(inviteCodeIssuer).issue();
		willAnswer(invocation -> invocation.getArgument(0)).given(roomGateway).save(any(Room.class));

		useCase.execute(new CreateRoomRequest("01JGILANG", "  Ngopi Sore "), presenter);

		then(roomGateway).should().addMember(eq("01JROOMNGOPI"), eq("01JGILANG"), any(Instant.class), eq(MemberRole.SUPER_ADMIN));
		then(presenter).should().present(viewCaptor.capture());
		softly.then(viewCaptor.getValue().name()).isEqualTo("Ngopi Sore");
		softly.then(viewCaptor.getValue().owner()).isTrue();
		softly.then(viewCaptor.getValue().role()).isEqualTo(MemberRole.SUPER_ADMIN);
		softly.then(viewCaptor.getValue().inviteCode()).isEqualTo("ABCDE12345");
	}

	@Test
	void givenABlankName_whenCreatingARoom_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new CreateRoomRequest("01JGILANG", "   "), presenter))
				.isInstanceOf(InvalidInputException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
