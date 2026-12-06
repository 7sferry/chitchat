package org.example.chitchat.core.room.leave;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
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
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultLeaveRoomUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private LeaveRoomPresenter presenter;
	@InjectMocks
	private DefaultLeaveRoomUseCase useCase;
	@Captor
	private ArgumentCaptor<ChatMessage> messageCaptor;

	@Test
	void givenAMember_whenLeaving_thenRemovesThemThenWritesAndAnnouncesALeftMessage(){
		willReturn(Optional.of(new Room("r-gym", "Gym", "01JCOACH", "GYMGYMGYM2", false, Instant.now(), null)))
				.given(roomGateway).findById("r-gym");
		willReturn(Optional.of(new RoomMember("01JBAYU", "bayu", "Bayu", Instant.now(), "01JMSG7", MemberRole.ADMIN)))
				.given(roomGateway).findMember("r-gym", "01JBAYU");
		willReturn("01JMSGLEFT").given(idGenerator).generateId();

		useCase.execute(new LeaveRoomRequest("01JBAYU", "r-gym"), presenter);

		InOrder order = inOrder(roomGateway, roomMembership, messageGateway, chatPublisher, presenter);
		order.verify(roomGateway).removeMember("r-gym", "01JBAYU");
		order.verify(roomMembership).forget("r-gym", "01JBAYU");
		order.verify(messageGateway).saveIfAbsent(messageCaptor.capture());
		order.verify(chatPublisher).publish(ChatEvent.memberLeft(messageCaptor.getValue()));
		order.verify(presenter).present();
		ChatMessage left = messageCaptor.getValue();
		softly.then(left.id()).isEqualTo("01JMSGLEFT");
		softly.then(left.kind()).isEqualTo(MessageKind.LEFT);
		softly.then(left.senderDisplayName()).isEqualTo("Bayu");
		softly.then(left.roomId()).isEqualTo("r-gym");
	}

	@Test
	void givenTheSuperAdmin_whenLeaving_thenConflicts(){
		willReturn(Optional.of(new Room("r-gym", "Gym", "01JCOACH", "GYMGYMGYM2", false, Instant.now(), null)))
				.given(roomGateway).findById("r-gym");

		softly.thenThrownBy(() -> useCase.execute(new LeaveRoomRequest("01JCOACH", "r-gym"), presenter))
				.isInstanceOf(ConflictException.class);
		then(roomGateway).should(never()).removeMember(anyString(), anyString());
		then(messageGateway).shouldHaveNoInteractions();
	}
}
