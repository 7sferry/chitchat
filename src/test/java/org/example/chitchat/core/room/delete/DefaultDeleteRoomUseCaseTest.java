package org.example.chitchat.core.room.delete;

import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultDeleteRoomUseCaseTest{
	private final RoomGateway roomGateway = mock(RoomGateway.class);
	private final RoomMembership roomMembership = mock(RoomMembership.class);
	private final ChatPublisher chatPublisher = mock(ChatPublisher.class);
	private final DefaultDeleteRoomUseCase useCase = new DefaultDeleteRoomUseCase(roomGateway, roomMembership, chatPublisher);

	@Test
	void theSuperAdminSoftDeletesTheRoomAndEveryoneIsToldAndForgotten(){
		DeleteRoomPresenter presenter = mock(DeleteRoomPresenter.class);
		ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
		given(roomGateway.findById("r-kos")).willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)));
		given(roomGateway.findMembers("r-kos")).willReturn(List.of(
				new RoomMember("01JBOS", "bos", "Bos", Instant.now(), null, MemberRole.SUPER_ADMIN),
				new RoomMember("01JANAK", "anak", "Anak", Instant.now(), null, MemberRole.MEMBER)));

		useCase.execute(new DeleteRoomRequest("01JBOS", "r-kos"), presenter);

		InOrder order = inOrder(roomGateway, roomMembership, chatPublisher, presenter);
		order.verify(roomGateway).save(saved.capture());
		order.verify(roomMembership).forget("r-kos", "01JBOS");
		order.verify(roomMembership).forget("r-kos", "01JANAK");
		order.verify(chatPublisher).publish(ChatEvent.roomDeleted("r-kos"));
		order.verify(presenter).present();
		assertThat(saved.getValue().isDeleted()).isTrue();
	}

	@Test
	void anAdminCannotDeleteTheRoom(){
		given(roomGateway.findById("r-kos")).willReturn(Optional.of(new Room("r-kos", "Kos", "01JBOS", "KOSKOS2345", false, Instant.now(), null)));

		assertThatThrownBy(() -> useCase.execute(new DeleteRoomRequest("01JWAKIL", "r-kos"), mock(DeleteRoomPresenter.class)))
				.isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).save(any(Room.class));
		then(chatPublisher).shouldHaveNoInteractions();
	}
}
