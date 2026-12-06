package org.example.chitchat.core.room.admin;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultSetAdminUseCaseTest{
	private static final Instant JOINED = Instant.parse("2026-12-01T09:00:00Z");
	private static final RoomMember DINA = new RoomMember("01JDINA", "dina", "Dina", JOINED, null, MemberRole.MEMBER);

	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final RoomMembership roomMembership = mock(RoomMembership.class);
	private final ChatPublisher chatPublisher = mock(ChatPublisher.class);
	private final DefaultSetAdminUseCase useCase = new DefaultSetAdminUseCase(roomGateway, roomMembership, chatPublisher);

	@BeforeEach
	void aRoom(){
		given(roomGateway.findById("r-kos")).willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)));
	}

	@Test
	void theSuperAdminAppointsAnAdminAndTheRoomIsTold(){
		SetAdminPresenter presenter = mock(SetAdminPresenter.class);
		given(roomGateway.findMember("r-kos", "01JDINA")).willReturn(Optional.of(DINA));
		given(roomGateway.setRole("r-kos", "01JDINA", MemberRole.ADMIN)).willReturn(true);

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", true), presenter);

		then(chatPublisher).should().publish(ChatEvent.roleChanged("r-kos", DINA.withRole(MemberRole.ADMIN)));
		then(presenter).should().present(DINA.withRole(MemberRole.ADMIN));
	}

	@Test
	void theSuperAdminRemovesAnAdmin(){
		SetAdminPresenter presenter = mock(SetAdminPresenter.class);
		given(roomGateway.findMember("r-kos", "01JDINA")).willReturn(Optional.of(DINA.withRole(MemberRole.ADMIN)));
		given(roomGateway.setRole("r-kos", "01JDINA", MemberRole.MEMBER)).willReturn(true);

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", false), presenter);

		then(chatPublisher).should().publish(ChatEvent.roleChanged("r-kos", DINA));
		then(presenter).should().present(DINA);
	}

	@Test
	void anUnchangedRoleIsNotAnnouncedAgain(){
		given(roomGateway.findMember("r-kos", "01JDINA")).willReturn(Optional.of(DINA.withRole(MemberRole.ADMIN)));

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", true), mock(SetAdminPresenter.class));

		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void anAdminCannotAppointOrRemoveAdmins(){
		assertThatThrownBy(() -> useCase.execute(new SetAdminRequest("01JWAKIL", "r-kos", "01JDINA", true),
				mock(SetAdminPresenter.class))).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).setRole(anyString(), anyString(), any(MemberRole.class));
	}

	@Test
	void theSuperAdminsOwnRoleIsFixed(){
		given(roomGateway.findMember("r-kos", "01JBOS"))
				.willReturn(Optional.of(new RoomMember("01JBOS", "bos", "Bos", JOINED, null, MemberRole.SUPER_ADMIN)));

		assertThatThrownBy(() -> useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JBOS", false),
				mock(SetAdminPresenter.class))).isInstanceOf(ConflictException.class);
	}

	@Test
	void aNonMemberCannotBeAppointed(){
		given(roomGateway.findMember("r-kos", "01JASING")).willReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JASING", true),
				mock(SetAdminPresenter.class))).isInstanceOf(NotFoundException.class);
	}
}
