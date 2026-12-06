package org.example.chitchat.core.room.delete;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultDeleteRoomUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private DeleteRoomPresenter presenter;
	@Captor
	private ArgumentCaptor<Room> saved;
	@InjectMocks
	private DefaultDeleteRoomUseCase useCase;

	@Test
	void givenTheSuperAdmin_whenDeletingTheRoom_thenSoftDeletesItTellsEveryoneAndForgetsTheirMembership(){
		willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)))
				.given(roomGateway).findById("r-kos");
		willReturn(List.of(
				new RoomMember("01JBOS", "bos", "Bos", Instant.now(), null, MemberRole.SUPER_ADMIN),
				new RoomMember("01JANAK", "anak", "Anak", Instant.now(), null, MemberRole.MEMBER)))
				.given(roomGateway).findMembers("r-kos");

		useCase.execute(new DeleteRoomRequest("01JBOS", "r-kos"), presenter);

		InOrder order = inOrder(roomGateway, roomMembership, chatPublisher, presenter);
		order.verify(roomGateway).save(saved.capture());
		order.verify(roomMembership).forget("r-kos", "01JBOS");
		order.verify(roomMembership).forget("r-kos", "01JANAK");
		order.verify(chatPublisher).publish(ChatEvent.roomDeleted("r-kos"));
		order.verify(presenter).present();
		softly.then(saved.getValue().isDeleted()).isTrue();
	}

	@Test
	void givenAnAdmin_whenDeletingTheRoom_thenForbids(){
		willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)))
				.given(roomGateway).findById("r-kos");

		softly.thenThrownBy(() -> useCase.execute(new DeleteRoomRequest("01JWAKIL", "r-kos"), presenter))
				.isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).save(any(Room.class));
		then(chatPublisher).shouldHaveNoInteractions();
	}
}
