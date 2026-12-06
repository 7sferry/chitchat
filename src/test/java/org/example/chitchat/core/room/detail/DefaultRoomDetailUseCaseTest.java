package org.example.chitchat.core.room.detail;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.MemberRole;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRoomDetailUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@InjectMocks
	private DefaultRoomDetailUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomDetailResponse> responseCaptor;

	@Test
	void returnsTheRoomWithItsMembers(){
		RoomDetailPresenter presenter = mock(RoomDetailPresenter.class);
		RoomMember kiki = new RoomMember("01JKIKI", "kiki", "Kiki", Instant.now(), null, MemberRole.SUPER_ADMIN);
		given(roomGateway.findById("r-band")).willReturn(Optional.of(new Room("r-band", "Band", "01JKIKI", "BANDBAND23", false, Instant.now(), null)));
		given(roomGateway.findMembers("r-band")).willReturn(List.of(kiki));

		useCase.execute(new RoomDetailRequest("01JKIKI", "r-band"), presenter);

		then(roomMembership).should().requireMember("r-band", "01JKIKI");
		then(presenter).should().present(responseCaptor.capture());
		thenSoftly(softly -> {
			softly.then(responseCaptor.getValue().room().name()).isEqualTo("Band");
			softly.then(responseCaptor.getValue().members()).containsExactly(kiki);
			softly.then(responseCaptor.getValue().room().role()).isEqualTo(MemberRole.SUPER_ADMIN);
			softly.then(responseCaptor.getValue().room().inviteCode()).isEqualTo("BANDBAND23");
		});
	}

	@Test
	void hidesRoomsFromNonMembers(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-band", "01JORANG");

		assertThatThrownBy(() -> useCase.execute(new RoomDetailRequest("01JORANG", "r-band"), mock(RoomDetailPresenter.class)))
				.isInstanceOf(NotFoundException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
