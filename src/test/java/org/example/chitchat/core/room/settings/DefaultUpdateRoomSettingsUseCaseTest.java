package org.example.chitchat.core.room.settings;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultUpdateRoomSettingsUseCaseTest{
	private static final Room KOS = new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null);
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private UpdateRoomSettingsPresenter presenter;
	@InjectMocks
	private DefaultUpdateRoomSettingsUseCase useCase;

	@Test
	void givenTheSuperAdmin_whenTurningOnJoinApproval_thenSavesAndAnnouncesIt(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");
		willAnswer(invocation -> invocation.getArgument(0)).given(roomGateway).save(any(Room.class));

		useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", true), presenter);

		then(roomGateway).should().save(argThat(Room::joinApproval));
		then(chatPublisher).should().publish(ChatEvent.roomUpdated("r-kos", true));
		then(presenter).should().present(argThat(view -> view.joinApproval() && view.owner()));
	}

	@Test
	void givenAnUnchangedSetting_whenUpdating_thenNothingIsSavedOrAnnounced(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");

		useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", false), presenter);

		then(roomGateway).should(never()).save(any(Room.class));
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenAnAdmin_whenChangingSettings_thenForbids(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");

		softly.thenThrownBy(() -> useCase.execute(new UpdateRoomSettingsRequest("01JWAKIL", "r-kos", true),
				presenter)).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).save(any(Room.class));
	}

	@Test
	void givenNoJoinApprovalValue_whenUpdating_thenRejects(){
		willReturn(Optional.of(KOS)).given(roomGateway).findById("r-kos");

		softly.thenThrownBy(() -> useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", null),
				presenter)).isInstanceOf(InvalidInputException.class);
		then(roomGateway).should(never()).save(any(Room.class));
	}
}
