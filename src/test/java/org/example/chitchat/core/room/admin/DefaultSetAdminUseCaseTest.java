package org.example.chitchat.core.room.admin;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultSetAdminUseCaseTest{
	private static final Room KOS = new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null);
	private static final Instant JOINED = Instant.parse("2026-12-01T09:00:00Z");
	private static final RoomMember DINA = new RoomMember("01JDINA", "dina", "Dina", JOINED, null, MemberRole.MEMBER);

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private SetAdminPresenter presenter;
	@InjectMocks
	private DefaultSetAdminUseCase useCase;

	@Test
	void givenTheSuperAdmin_whenAppointingAMember_thenTheMemberBecomesAdminAndTheRoomIsTold(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willReturn(Optional.of(DINA)).given(roomGateway).findMember("r-kos", "01JDINA");
		willReturn(true).given(roomGateway).setRole("r-kos", "01JDINA", MemberRole.ADMIN);

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", true), presenter);

		then(chatPublisher).should().publish(ChatEvent.roleChanged("r-kos", DINA.withRole(MemberRole.ADMIN)));
		then(presenter).should().present(DINA.withRole(MemberRole.ADMIN));
	}

	@Test
	void givenTheSuperAdmin_whenRemovingAnAdmin_thenTheAdminBecomesAMember(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willReturn(Optional.of(DINA.withRole(MemberRole.ADMIN))).given(roomGateway).findMember("r-kos", "01JDINA");
		willReturn(true).given(roomGateway).setRole("r-kos", "01JDINA", MemberRole.MEMBER);

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", false), presenter);

		then(chatPublisher).should().publish(ChatEvent.roleChanged("r-kos", DINA));
		then(presenter).should().present(DINA);
	}

	@Test
	void givenAnAdmin_whenAppointedAgain_thenNothingIsAnnounced(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willReturn(Optional.of(DINA.withRole(MemberRole.ADMIN))).given(roomGateway).findMember("r-kos", "01JDINA");

		useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JDINA", true), presenter);

		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenAnAdmin_whenAppointingAnAdmin_thenForbids(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");

		softly.thenThrownBy(() -> useCase.execute(new SetAdminRequest("01JWAKIL", "r-kos", "01JDINA", true),
				presenter)).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).setRole(anyString(), anyString(), any(MemberRole.class));
	}

	@Test
	void givenTheSuperAdmin_whenChangingTheirOwnRole_thenConflicts(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willReturn(Optional.of(new RoomMember("01JBOS", "bos", "Bos", JOINED, null, MemberRole.SUPER_ADMIN)))
				.given(roomGateway).findMember("r-kos", "01JBOS");

		softly.thenThrownBy(() -> useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JBOS", false),
				presenter)).isInstanceOf(ConflictException.class);
	}

	@Test
	void givenANonMember_whenAppointed_thenNotFound(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willReturn(Optional.empty()).given(roomGateway).findMember("r-kos", "01JASING");

		softly.thenThrownBy(() -> useCase.execute(new SetAdminRequest("01JBOS", "r-kos", "01JASING", true),
				presenter)).isInstanceOf(NotFoundException.class);
	}
}
