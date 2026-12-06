package org.example.chitchat.core.room.detail;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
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

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.BDDMockito.willThrow;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultRoomDetailUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private RoomDetailPresenter presenter;
	@InjectMocks
	private DefaultRoomDetailUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomDetailResponse> responseCaptor;

	@Test
	void givenTheSuperAdmin_whenViewingTheRoom_thenReturnsItsMembersRoleAndInviteCode(){
		RoomMember kiki = new RoomMember("01JKIKI", "kiki", "Kiki", Instant.now(), null, MemberRole.SUPER_ADMIN);
		willReturn(Optional.of(new Room("r-band", "Band", "01JKIKI", "BANDBAND23", false, Instant.now(), null)))
				.given(roomGateway).findById("r-band");
		willReturn(List.of(kiki)).given(roomGateway).findMembers("r-band");

		useCase.execute(new RoomDetailRequest("01JKIKI", "r-band"), presenter);

		then(roomMembership).should().requireMember("r-band", "01JKIKI");
		then(presenter).should().present(responseCaptor.capture());
		softly.then(responseCaptor.getValue().room().name()).isEqualTo("Band");
		softly.then(responseCaptor.getValue().members()).containsExactly(kiki);
		softly.then(responseCaptor.getValue().room().role()).isEqualTo(MemberRole.SUPER_ADMIN);
		softly.then(responseCaptor.getValue().room().inviteCode()).isEqualTo("BANDBAND23");
	}

	@Test
	void givenANonMember_whenViewingTheRoom_thenNotFound(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-band", "01JORANG");

		softly.thenThrownBy(() -> useCase.execute(new RoomDetailRequest("01JORANG", "r-band"), presenter))
				.isInstanceOf(NotFoundException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
