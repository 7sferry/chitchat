package org.example.chitchat.core.room.list;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultListRoomsUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@InjectMocks
	private DefaultListRoomsUseCase useCase;
	@Captor
	private ArgumentCaptor<ListRoomsResponse> responseCaptor;

	@Test
	void hidesTheInviteCodeOfRoomsTheViewerDoesNotOwn(){
		ListRoomsPresenter presenter = mock(ListRoomsPresenter.class);
		given(roomGateway.findByMember("01JFAJAR")).willReturn(List.of(
				new Room("r-mine", "Futsal", "01JFAJAR", "FUTSAL2345", Instant.now()),
				new Room("r-other", "Arisan", "01JIBU", "ARISAN2345", Instant.now())));

		useCase.execute(new ListRoomsRequest("01JFAJAR"), presenter);

		then(presenter).should().present(responseCaptor.capture());
		thenSoftly(softly -> {
			softly.then(responseCaptor.getValue().rooms()).hasSize(2);
			softly.then(responseCaptor.getValue().rooms().get(0).inviteCode()).isEqualTo("FUTSAL2345");
			softly.then(responseCaptor.getValue().rooms().get(1).inviteCode()).isNull();
			softly.then(responseCaptor.getValue().rooms().get(1).owner()).isFalse();
		});
	}
}
