package org.example.chitchat.core.room.join;

import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultJoinRoomUseCaseTest{
	private static final Room OPEN = new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", false, Instant.now(), null);
	private static final Room GATED = new Room("r-kumpul", "Kumpul", "01JBOS", "KMPXYZ2345", true, Instant.now(), null);

	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final MessageGateway messageGateway = mock(MessageGateway.class);
	private final ChatPublisher chatPublisher = mock(ChatPublisher.class);
	private final IdGenerator idGenerator = mock(IdGenerator.class);
	private final DefaultJoinRoomUseCase useCase = new DefaultJoinRoomUseCase(roomGateway,
			new RoomNotifier(roomGateway, messageGateway, chatPublisher, idGenerator), idGenerator);

	@Test
	void joinsAnOpenRoomThenWritesAndAnnouncesAJoinedMessage(){
		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		ArgumentCaptor<JoinRoomResponse> captor = ArgumentCaptor.forClass(JoinRoomResponse.class);
		Instant joinedAt = Instant.parse("2026-12-06T08:00:00Z");
		RoomMember lala = new RoomMember("01JLALA", "lala", "Lala", joinedAt, null, MemberRole.MEMBER);
		ChatMessage joined = new ChatMessage("01JMSGJOIN", "r-kumpul", "01JLALA", "lala", "Lala", "", joinedAt,
				"01JMSGJOIN", MessageKind.JOINED);
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(OPEN));
		given(roomGateway.findMember("r-kumpul", "01JLALA")).willReturn(Optional.empty(), Optional.of(lala));
		given(roomGateway.addMember(eq("r-kumpul"), eq("01JLALA"), any(Instant.class), eq(MemberRole.MEMBER))).willReturn(true);
		given(idGenerator.generateId()).willReturn("01JMSGJOIN");

		useCase.execute(new JoinRoomRequest("01JLALA", " kmpxyz2345 "), presenter);

		then(messageGateway).should().saveIfAbsent(joined);
		then(chatPublisher).should().publish(ChatEvent.memberJoined(lala, joined));
		then(presenter).should().present(captor.capture());
		thenSoftly(softly -> {
			softly.then(captor.getValue().status()).isEqualTo(JoinStatus.JOINED);
			softly.then(captor.getValue().room().id()).isEqualTo("r-kumpul");
			softly.then(captor.getValue().room().role()).isEqualTo(MemberRole.MEMBER);
			softly.then(captor.getValue().room().inviteCode()).isNull();
		});
	}

	@Test
	void joiningTwiceIsANoOp(){
		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(GATED));
		given(roomGateway.findMember("r-kumpul", "01JLALA"))
				.willReturn(Optional.of(new RoomMember("01JLALA", "lala", "Lala", Instant.now(), null, MemberRole.ADMIN)));

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(roomGateway).should(never()).addJoinRequest(anyString(), anyString(), anyString(), any(Instant.class));
		then(chatPublisher).shouldHaveNoInteractions();
		then(presenter).should().present(argThat(response ->
				response.status() == JoinStatus.JOINED && response.room().role() == MemberRole.ADMIN));
	}

	@Test
	void aRoomThatNeedsApprovalGetsARequestAndTellsItsAdmins(){
		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		JoinRequest request = new JoinRequest("01JREQ", "r-kumpul", "Kumpul", "01JLALA", "lala", "Lala", Instant.now());
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(GATED));
		given(idGenerator.generateId()).willReturn("01JREQ");
		given(roomGateway.addJoinRequest(eq("01JREQ"), eq("r-kumpul"), eq("01JLALA"), any(Instant.class))).willReturn(true);
		given(roomGateway.findJoinRequest("r-kumpul", "01JLALA")).willReturn(Optional.of(request));
		given(roomGateway.findMembers("r-kumpul")).willReturn(List.of(
				new RoomMember("01JBOS", "bos", "Bos", Instant.now(), null, MemberRole.SUPER_ADMIN),
				new RoomMember("01JWAKIL", "wakil", "Wakil", Instant.now(), null, MemberRole.ADMIN),
				new RoomMember("01JWARGA", "warga", "Warga", Instant.now(), null, MemberRole.MEMBER)));

		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(chatPublisher).should().publishToUser("01JBOS", ChatEvent.joinRequested(request));
		then(chatPublisher).should().publishToUser("01JWAKIL", ChatEvent.joinRequested(request));
		then(chatPublisher).should(never()).publishToUser(eq("01JWARGA"), any(ChatEvent.class));
		then(presenter).should().present(JoinRoomResponse.pending(request));
	}

	@Test
	void askingAgainWhilePendingDoesNotNotifyTwice(){
		JoinRequest request = new JoinRequest("01JREQ", "r-kumpul", "Kumpul", "01JLALA", "lala", "Lala", Instant.now());
		given(roomGateway.findByInviteCode("KMPXYZ2345")).willReturn(Optional.of(GATED));
		given(idGenerator.generateId()).willReturn("01JREQ2");
		given(roomGateway.findJoinRequest("r-kumpul", "01JLALA")).willReturn(Optional.of(request));

		JoinRoomPresenter presenter = mock(JoinRoomPresenter.class);
		useCase.execute(new JoinRoomRequest("01JLALA", "KMPXYZ2345"), presenter);

		then(chatPublisher).shouldHaveNoInteractions();
		then(presenter).should().present(JoinRoomResponse.pending(request));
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
