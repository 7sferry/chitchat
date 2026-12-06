package org.example.chitchat.core.room.join;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.JoinRequest;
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
class DefaultJoinRoomUseCaseTest{
	private static final Room OPEN = new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", false, Instant.now(), null);
	private static final Room GATED = new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", true, Instant.now(), null);
	private static final RoomMember LALA = new RoomMember("01JLALA", "lala", "Lala", Instant.now(), null, MemberRole.MEMBER);
	private static final JoinRequest REQUEST = new JoinRequest("01JREQ", "r-kumpul", "Kumpul", "01JLALA", "lala", "Lala",
			Instant.now());

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomNotifier roomNotifier;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private JoinRoomPresenter presenter;
	@Captor
	private ArgumentCaptor<JoinRoomResponse> responseCaptor;
	@InjectMocks
	private DefaultJoinRoomUseCase useCase;

	@Test
	void givenAnOpenRoom_whenJoining_thenJoinsAsAMemberAndIsAnnounced(){
		willReturn(Optional.of(OPEN)).given(roomGateway).findByInviteCode("KMPXYZ2345");
		willReturn(Optional.empty(), Optional.of(LALA)).given(roomGateway).findMember("r-kumpul", "01JLALA");
		willReturn(true).given(roomGateway).addMember(eq("r-kumpul"), eq("01JLALA"), any(Instant.class), eq(MemberRole.MEMBER));

		useCase.execute(new JoinRoomRequest("01JLALA", " kmpxyz2345 "), presenter);

		then(roomNotifier).should().announceJoined("r-kumpul", LALA);
		then(presenter).should().present(responseCaptor.capture());
		softly.then(responseCaptor.getValue().status()).isEqualTo(JoinStatus.JOINED);
		softly.then(responseCaptor.getValue().room().id()).isEqualTo("r-kumpul");
		softly.then(responseCaptor.getValue().room().role()).isEqualTo(MemberRole.MEMBER);
		softly.then(responseCaptor.getValue().room().inviteCode()).isNull();
	}

	@Test
	void givenAStalePendingRequest_whenJoiningAnOpenRoom_thenTheRequestIsClosedForItsAdmins(){
		willReturn(Optional.of(OPEN)).given(roomGateway).findByInviteCode("KMPXYZ2345");
		willReturn(Optional.empty(), Optional.of(LALA)).given(roomGateway).findMember("r-kumpul", "01JLALA");
		willReturn(true).given(roomGateway).addMember(eq("r-kumpul"), eq("01JLALA"), any(Instant.class), eq(MemberRole.MEMBER));
		willReturn(Optional.of(REQUEST)).given(roomGateway).findJoinRequest("r-kumpul", "01JLALA");
		willReturn(true).given(roomGateway).removeJoinRequest("01JREQ");

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomNotifier).should().toModerators("r-kumpul", ChatEvent.joinRequestClosed(REQUEST));
	}

	@Test
	void givenAnExistingMember_whenJoiningAgain_thenNothingChanges(){
		willReturn(Optional.of(GATED)).given(roomGateway).findByInviteCode("KMPXYZ2345");
		willReturn(Optional.of(LALA.withRole(MemberRole.ADMIN))).given(roomGateway).findMember("r-kumpul", "01JLALA");

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(roomGateway).should(never()).addJoinRequest(anyString(), anyString(), anyString(), any(Instant.class));
		then(roomNotifier).shouldHaveNoInteractions();
		then(presenter).should().present(responseCaptor.capture());
		softly.then(responseCaptor.getValue().status()).isEqualTo(JoinStatus.JOINED);
		softly.then(responseCaptor.getValue().room().role()).isEqualTo(MemberRole.ADMIN);
	}

	@Test
	void givenARoomThatNeedsApproval_whenJoining_thenCreatesARequestAndTellsItsAdmins(){
		willReturn(Optional.of(GATED)).given(roomGateway).findByInviteCode("KMPXYZ2345");
		willReturn("01JREQ").given(idGenerator).generateId();
		willReturn(true).given(roomGateway).addJoinRequest(eq("01JREQ"), eq("r-kumpul"), eq("01JLALA"), any(Instant.class));
		willReturn(Optional.of(REQUEST)).given(roomGateway).findJoinRequest("r-kumpul", "01JLALA");

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(roomNotifier).should().toModerators("r-kumpul", ChatEvent.joinRequested(REQUEST));
		then(presenter).should().present(JoinRoomResponse.pending(REQUEST));
	}

	@Test
	void givenAPendingRequest_whenJoiningAgain_thenAdminsAreNotToldTwice(){
		willReturn(Optional.of(GATED)).given(roomGateway).findByInviteCode("KMPXYZ2345");
		willReturn("01JREQ2").given(idGenerator).generateId();
		willReturn(false).given(roomGateway).addJoinRequest(eq("01JREQ2"), eq("r-kumpul"), eq("01JLALA"), any(Instant.class));
		willReturn(Optional.of(REQUEST)).given(roomGateway).findJoinRequest("r-kumpul", "01JLALA");

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomNotifier).shouldHaveNoInteractions();
		then(presenter).should().present(JoinRoomResponse.pending(REQUEST));
	}

	@Test
	void givenARevokedCode_whenJoining_thenNotFound(){
		willReturn(Optional.empty()).given(roomGateway).findByInviteCode("D1DC0DE234");

		softly.thenThrownBy(() -> useCase.execute(new JoinRoomRequest("01JLALA", "D1DC0DE234"), presenter))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void givenAMalformedCode_whenJoining_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new JoinRoomRequest("01JLALA", "nope"), presenter))
				.isInstanceOf(InvalidInputException.class);
		then(roomGateway).shouldHaveNoInteractions();
	}
}
