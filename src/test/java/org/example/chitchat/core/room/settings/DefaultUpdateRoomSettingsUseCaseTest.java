package org.example.chitchat.core.room.settings;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultUpdateRoomSettingsUseCaseTest{
	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final RoomMembership roomMembership = mock(RoomMembership.class);
	private final ChatPublisher chatPublisher = mock(ChatPublisher.class);
	private final DefaultUpdateRoomSettingsUseCase useCase = new DefaultUpdateRoomSettingsUseCase(roomGateway, roomMembership,
			chatPublisher);

	@BeforeEach
	void aRoom(){
		given(roomGateway.findById("r-kos")).willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)));
		given(roomGateway.save(any(Room.class))).willAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void theSuperAdminTurnsOnJoinApproval(){
		UpdateRoomSettingsPresenter presenter = mock(UpdateRoomSettingsPresenter.class);

		useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", true), presenter);

		then(roomGateway).should().save(argThat(Room::joinApproval));
		then(chatPublisher).should().publish(ChatEvent.roomUpdated("r-kos", true));
		then(presenter).should().present(argThat(view -> view.joinApproval() && view.owner()));
	}

	@Test
	void anUnchangedSettingIsNotSavedOrAnnounced(){
		useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", false), mock(UpdateRoomSettingsPresenter.class));

		then(roomGateway).should(never()).save(any(Room.class));
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void onlyTheSuperAdminChangesSettings(){
		assertThatThrownBy(() -> useCase.execute(new UpdateRoomSettingsRequest("01JWAKIL", "r-kos", true),
				mock(UpdateRoomSettingsPresenter.class))).isInstanceOf(ForbiddenException.class);
		assertThatThrownBy(() -> useCase.execute(new UpdateRoomSettingsRequest("01JBOS", "r-kos", null),
				mock(UpdateRoomSettingsPresenter.class))).isInstanceOf(InvalidInputException.class);
		then(roomGateway).should(never()).save(any(Room.class));
	}
}
