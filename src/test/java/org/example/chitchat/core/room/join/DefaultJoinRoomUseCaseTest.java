package org.example.chitchat.core.room.join;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultJoinRoomUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private ChatPublisher chatPublisher;
	@InjectMocks
	private DefaultJoinRoomUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomView> viewCaptor;

	@Test
	void joinsAndAnnouncesTheNewMember(){
		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		RoomMember lala = new RoomMember("01JLALA", "lala", "Lala", Instant.now());
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", Instant.now())));
		given(roomGateway.isMember("r-kumpul", "01JLALA")).willReturn(false);
		given(roomGateway.addMember(eq("r-kumpul"), eq("01JLALA"), any(Instant.class))).willReturn(true);
		given(roomGateway.findMember("r-kumpul", "01JLALA")).willReturn(Optional.of(lala));

		useCase.execute(new JoinRoomRequest("01JLALA", " kmpxyz2345 "), presenter);

		then(chatPublisher).should().publish(ChatEvent.memberJoined("r-kumpul", lala));
		then(presenter).should().present(viewCaptor.capture());
		thenSoftly(softly -> {
			softly.then(viewCaptor.getValue().id()).isEqualTo("r-kumpul");
			softly.then(viewCaptor.getValue().inviteCode()).isNull();
		});
	}

	@Test
	void joiningTwiceIsANoOp(){
		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", Instant.now())));
		given(roomGateway.isMember("r-kumpul", "01JLALA")).willReturn(true);

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class));
		then(chatPublisher).shouldHaveNoInteractions();
		then(presenter).should().present(any(RoomView.class));
	}

	@Test
	void rejectsARevokedCode(){
		given(roomGateway.findByInviteCode("D1DC0DE234")).willReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.execute(new JoinRoomRequest("01JLALA", "D1DC0DE234"), mock(JoinRoomPresenter.class)))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void rejectsAMalformedCode(){
		assertThatThrownBy(() -> useCase.execute(new JoinRoomRequest("01JLALA", "nope"), mock(JoinRoomPresenter.class)))
				.isInstanceOf(InvalidInputException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
