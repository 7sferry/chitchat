package org.example.chitchat.core.room.request;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultListJoinRequestsUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private ListJoinRequestsPresenter presenter;
	@Mock
	private RoomMembership roomMembership;
	@InjectMocks
	private DefaultListJoinRequestsUseCase useCase;

	@Test
	void givenAnAdmin_whenListingJoinRequests_thenSeesTheRoomsPendingRequests(){
		JoinRequest tono = new JoinRequest("01JREQ", "r-kos", "Kos", "01JTONO", "tono", "Tono", Instant.now());
		willReturn(Optional.of(new RoomMember("01JWAKIL", "wakil", "Wakil", Instant.now(), null, MemberRole.ADMIN)))
				.given(roomGateway).findMember("r-kos", "01JWAKIL");
		willReturn(List.of(tono)).given(roomGateway).findJoinRequests("r-kos");

		useCase.execute(new ListJoinRequestsRequest("01JWAKIL", "r-kos"), presenter);

		then(presenter).should().present(new JoinRequestsResponse(List.of(tono)));
	}

	@Test
	void givenAPlainMember_whenListingJoinRequests_thenForbids(){
		willReturn(Optional.of(new RoomMember("01JWARGA", "warga", "Warga", Instant.now(), null, MemberRole.MEMBER)))
				.given(roomGateway).findMember("r-kos", "01JWARGA");

		softly.thenThrownBy(() -> useCase.execute(new ListJoinRequestsRequest("01JWARGA", "r-kos"),
				presenter)).isInstanceOf(ForbiddenException.class);
	}
}
