package org.example.chitchat.core.room.request;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultResolveJoinRequestUseCaseTest{
	private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");
	private static final JoinRequest TONO = new JoinRequest("01JREQ", "r-kos", "Kos", "01JTONO", "tono", "Tono", NOW);
	private static final RoomMember WAKIL = new RoomMember("01JWAKIL", "wakil", "Wakil", NOW, null, MemberRole.ADMIN);
	private static final RoomMember WARGA = new RoomMember("01JWARGA", "warga", "Warga", NOW, null, MemberRole.MEMBER);

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private RoomNotifier roomNotifier;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private ResolveJoinRequestPresenter presenter;
	@InjectMocks
	private DefaultResolveJoinRequestUseCase useCase;

	@Test
	void givenAnAdmin_whenApproving_thenTheRequesterJoinsAndEveryoneConcernedIsTold(){
		RoomMember tono = new RoomMember("01JTONO", "tono", "Tono", NOW, null, MemberRole.MEMBER);
		willReturn(Optional.of(WAKIL)).given(roomGateway).findMember("r-kos", "01JWAKIL");
		willReturn(Optional.of(TONO)).given(roomGateway).findJoinRequest("01JREQ");
		willReturn(true).given(roomGateway).removeJoinRequest("01JREQ");
		willReturn(true).given(roomGateway).addMember(eq("r-kos"), eq("01JTONO"), any(Instant.class), eq(MemberRole.MEMBER));
		willReturn(Optional.of(tono)).given(roomGateway).findMember("r-kos", "01JTONO");

		useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", true), presenter);

		then(roomNotifier).should().announceJoined("r-kos", tono);
		then(chatPublisher).should().publishToUser("01JTONO", ChatEvent.joinApproved(TONO));
		then(roomNotifier).should().toModerators("r-kos", ChatEvent.joinRequestClosed(TONO));
		then(presenter).should().present();
	}

	@Test
	void givenAnAdmin_whenRejecting_thenNoOneJoinsAndTheRequesterIsTold(){
		willReturn(Optional.of(WAKIL)).given(roomGateway).findMember("r-kos", "01JWAKIL");
		willReturn(Optional.of(TONO)).given(roomGateway).findJoinRequest("01JREQ");
		willReturn(true).given(roomGateway).removeJoinRequest("01JREQ");

		useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", false), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(roomNotifier).should(never()).announceJoined(anyString(), any(RoomMember.class));
		then(chatPublisher).should().publishToUser("01JTONO", ChatEvent.joinRejected(TONO));
		then(roomNotifier).should().toModerators("r-kos", ChatEvent.joinRequestClosed(TONO));
	}

	@Test
	void givenAPlainMember_whenResolving_thenForbids(){
		willReturn(Optional.of(WARGA)).given(roomGateway).findMember("r-kos", "01JWARGA");

		softly.thenThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWARGA", "r-kos", "01JREQ", true), presenter))
				.isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).removeJoinRequest(anyString());
	}

	@Test
	void givenARequestAnotherAdminResolvedFirst_whenResolving_thenNotFound(){
		willReturn(Optional.of(WAKIL)).given(roomGateway).findMember("r-kos", "01JWAKIL");
		willReturn(Optional.of(TONO)).given(roomGateway).findJoinRequest("01JREQ");
		willReturn(false).given(roomGateway).removeJoinRequest("01JREQ");

		softly.thenThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", true), presenter))
				.isInstanceOf(NotFoundException.class);
		then(chatPublisher).shouldHaveNoInteractions();
		then(roomNotifier).shouldHaveNoInteractions();
	}

	@Test
	void givenARequestOfAnotherRoom_whenAnAdminOfThatRoomResolvesIt_thenNotFound(){
		willReturn(Optional.of(WAKIL)).given(roomGateway).findMember("r-lain", "01JWAKIL");
		willReturn(Optional.of(TONO)).given(roomGateway).findJoinRequest("01JREQ");

		softly.thenThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-lain", "01JREQ", true), presenter))
				.isInstanceOf(NotFoundException.class);
		then(roomGateway).should(never()).removeJoinRequest(anyString());
	}
}
