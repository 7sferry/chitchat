package org.example.chitchat.core.room.create;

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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultCreateRoomUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private InviteCodeIssuer inviteCodeIssuer;
	@Mock
	private IdGenerator idGenerator;
	@InjectMocks
	private DefaultCreateRoomUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomView> viewCaptor;

	@Test
	void createsTheRoomAndAddsTheOwnerAsMember(){
		CreateRoomPresenter presenter = mock(CreateRoomPresenter.class);
		given(idGenerator.generateId()).willReturn("01JROOMNGOPI");
		given(inviteCodeIssuer.issue()).willReturn(new InviteCode("ABCDE12345"));
		given(roomGateway.save(any(Room.class))).willAnswer(invocation -> invocation.getArgument(0));

		useCase.execute(new CreateRoomRequest("01JGILANG", "  Ngopi Sore "), presenter);

		then(roomGateway).should().addMember(eq("01JROOMNGOPI"), eq("01JGILANG"), any(Instant.class), eq(MemberRole.SUPER_ADMIN));
		then(presenter).should().present(viewCaptor.capture());
		thenSoftly(softly -> {
			softly.then(viewCaptor.getValue().name()).isEqualTo("Ngopi Sore");
			softly.then(viewCaptor.getValue().owner()).isTrue();
			softly.then(viewCaptor.getValue().role()).isEqualTo(MemberRole.SUPER_ADMIN);
			softly.then(viewCaptor.getValue().inviteCode()).isEqualTo("ABCDE12345");
		});
	}

	@Test
	void rejectsABlankName(){
		assertThatThrownBy(() -> useCase.execute(new CreateRoomRequest("01JGILANG", "   "), mock(CreateRoomPresenter.class)))
				.isInstanceOf(InvalidInputException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
