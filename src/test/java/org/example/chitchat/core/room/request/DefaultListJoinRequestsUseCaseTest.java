package org.example.chitchat.core.room.request;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultListJoinRequestsUseCaseTest{
	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final DefaultListJoinRequestsUseCase useCase = new DefaultListJoinRequestsUseCase(roomGateway,
			mock(RoomMembership.class));

	@Test
	void adminsSeeTheRoomsPendingRequests(){
		JoinRequest tono = new JoinRequest("01JREQ", "r-kos", "Kos", "01JTONO", "tono", "Tono", Instant.now());
		given(roomGateway.findMember("r-kos", "01JWAKIL"))
				.willReturn(Optional.of(new RoomMember("01JWAKIL", "wakil", "Wakil", Instant.now(), null, MemberRole.ADMIN)));
		given(roomGateway.findJoinRequests("r-kos")).willReturn(List.of(tono));
		ListJoinRequestsPresenter presenter = mock(ListJoinRequestsPresenter.class);

		useCase.execute(new ListJoinRequestsRequest("01JWAKIL", "r-kos"), presenter);

		then(presenter).should().present(new JoinRequestsResponse(List.of(tono)));
	}

	@Test
	void plainMembersDoNot(){
		given(roomGateway.findMember("r-kos", "01JWARGA"))
				.willReturn(Optional.of(new RoomMember("01JWARGA", "warga", "Warga", Instant.now(), null, MemberRole.MEMBER)));

		assertThatThrownBy(() -> useCase.execute(new ListJoinRequestsRequest("01JWARGA", "r-kos"),
				mock(ListJoinRequestsPresenter.class))).isInstanceOf(ForbiddenException.class);
	}
}
