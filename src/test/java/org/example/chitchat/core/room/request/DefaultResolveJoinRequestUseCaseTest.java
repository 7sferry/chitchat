package org.example.chitchat.core.room.request;

import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.chat.ChatEventType;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

class DefaultResolveJoinRequestUseCaseTest{
	private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");
	private static final JoinRequest TONO = new JoinRequest("01JREQ", "r-kos", "Kos", "01JTONO", "tono", "Tono", NOW);
	private static final RoomMember BOS = new RoomMember("01JBOS", "bos", "Bos", NOW, null, MemberRole.SUPER_ADMIN);
	private static final RoomMember WAKIL = new RoomMember("01JWAKIL", "wakil", "Wakil", NOW, null, MemberRole.ADMIN);
	private static final RoomMember WARGA = new RoomMember("01JWARGA", "warga", "Warga", NOW, null, MemberRole.MEMBER);

	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final RoomMembership roomMembership = mock(RoomMembership.class);
	private final MessageGateway messageGateway = mock(MessageGateway.class);
	private final ChatPublisher chatPublisher = mock(ChatPublisher.class);
	private final IdGenerator idGenerator = mock(IdGenerator.class);
	private final DefaultResolveJoinRequestUseCase useCase = new DefaultResolveJoinRequestUseCase(roomGateway, roomMembership,
			new RoomNotifier(roomGateway, messageGateway, chatPublisher, idGenerator), chatPublisher);

	@BeforeEach
	void aPendingRequest(){
		given(roomGateway.findMember("r-kos", "01JWAKIL")).willReturn(Optional.of(WAKIL));
		given(roomGateway.findMember("r-kos", "01JWARGA")).willReturn(Optional.of(WARGA));
		given(roomGateway.findJoinRequest("01JREQ")).willReturn(Optional.of(TONO));
		given(roomGateway.removeJoinRequest("01JREQ")).willReturn(true);
		given(roomGateway.findMembers("r-kos")).willReturn(List.of(BOS, WAKIL, WARGA));
	}

	@Test
	void anAdminApprovesTheMemberJoinsAndEveryoneConcernedIsTold(){
		RoomMember tono = new RoomMember("01JTONO", "tono", "Tono", NOW, null, MemberRole.MEMBER);
		given(roomGateway.addMember(eq("r-kos"), eq("01JTONO"), any(Instant.class), eq(MemberRole.MEMBER))).willReturn(true);
		given(roomGateway.findMember("r-kos", "01JTONO")).willReturn(Optional.of(tono));
		given(idGenerator.generateId()).willReturn("01JMSGJOIN");
		ResolveJoinRequestPresenter presenter = mock(ResolveJoinRequestPresenter.class);

		useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", true), presenter);

		then(messageGateway).should().saveIfAbsent(argThat(message -> message.kind() == MessageKind.JOINED));
		then(chatPublisher).should().publish(argThat(event -> event.type() == ChatEventType.MEMBER_JOINED));
		then(chatPublisher).should().publishToUser("01JTONO", ChatEvent.joinApproved(TONO));
		then(chatPublisher).should().publishToUser("01JBOS", ChatEvent.joinRequestClosed(TONO));
		then(chatPublisher).should().publishToUser("01JWAKIL", ChatEvent.joinRequestClosed(TONO));
		then(chatPublisher).should(never()).publishToUser(eq("01JWARGA"), any(ChatEvent.class));
		then(presenter).should().present();
	}

	@Test
	void anAdminRejectsAndNoOneJoins(){
		useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", false),
				mock(ResolveJoinRequestPresenter.class));

		then(roomGateway).should(never()).addMember(anyString(), anyString(), any(Instant.class), any(MemberRole.class));
		then(chatPublisher).should().publishToUser("01JTONO", ChatEvent.joinRejected(TONO));
		then(chatPublisher).should().publishToUser("01JBOS", ChatEvent.joinRequestClosed(TONO));
	}

	@Test
	void aPlainMemberCannotResolveRequests(){
		assertThatThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWARGA", "r-kos", "01JREQ", true),
				mock(ResolveJoinRequestPresenter.class))).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).removeJoinRequest(anyString());
	}

	@Test
	void aRequestResolvedByAnotherAdminFirstIsNotFound(){
		given(roomGateway.removeJoinRequest("01JREQ")).willReturn(false);

		assertThatThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-kos", "01JREQ", true),
				mock(ResolveJoinRequestPresenter.class))).isInstanceOf(NotFoundException.class);
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void aRequestOfAnotherRoomIsNotFound(){
		assertThatThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-lain", "01JREQ", true),
				mock(ResolveJoinRequestPresenter.class))).isInstanceOf(ForbiddenException.class);
		given(roomGateway.findMember("r-lain", "01JWAKIL")).willReturn(Optional.of(WAKIL));
		assertThatThrownBy(() -> useCase.execute(new ResolveJoinRequestRequest("01JWAKIL", "r-lain", "01JREQ", true),
				mock(ResolveJoinRequestPresenter.class))).isInstanceOf(NotFoundException.class);
		then(roomGateway).should(never()).removeJoinRequest(anyString());
	}
}
