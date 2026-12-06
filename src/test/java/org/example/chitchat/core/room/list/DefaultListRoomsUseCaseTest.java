package org.example.chitchat.core.room.list;

import org.example.chitchat.core.room.MemberRoom;
import org.example.chitchat.core.room.RoomGateway;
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
	void showsTheInviteCodeOnlyToAdmins(){
		ListRoomsPresenter presenter = mock(ListRoomsPresenter.class);
		given(roomGateway.findByMember("01JFAJAR")).willReturn(List.of(
				new MemberRoom(new Room("r-mine", "Futsal", "01JFAJAR", "FUTSAL2345", false, Instant.now(), null), MemberRole.SUPER_ADMIN),
				new MemberRoom(new Room("r-other", "Arisan", "01JIBU", "ARISAN2345", true, Instant.now(), null), MemberRole.MEMBER),
				new MemberRoom(new Room("r-helped", "Ronda", "01JPAK", "RONDA23456", false, Instant.now(), null), MemberRole.ADMIN)));

		useCase.execute(new ListRoomsRequest("01JFAJAR"), presenter);

		then(presenter).should().present(responseCaptor.capture());
		thenSoftly(softly -> {
			softly.then(responseCaptor.getValue().rooms()).hasSize(3);
			softly.then(responseCaptor.getValue().rooms().get(0).inviteCode()).isEqualTo("FUTSAL2345");
			softly.then(responseCaptor.getValue().rooms().get(1).inviteCode()).isNull();
			softly.then(responseCaptor.getValue().rooms().get(1).owner()).isFalse();
			softly.then(responseCaptor.getValue().rooms().get(1).joinApproval()).isTrue();
			softly.then(responseCaptor.getValue().rooms().get(2).inviteCode()).isEqualTo("RONDA23456");
			softly.then(responseCaptor.getValue().rooms().get(2).role()).isEqualTo(MemberRole.ADMIN);
		});
	}
}
