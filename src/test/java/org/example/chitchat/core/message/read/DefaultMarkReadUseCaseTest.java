package org.example.chitchat.core.message.read;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultMarkReadUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private MarkReadPresenter presenter;
	@InjectMocks
	private DefaultMarkReadUseCase useCase;

	@Test
	void givenANewerMessage_whenMarkingRead_thenMovesTheCursorAndBroadcastsIt(){
		willReturn(true).given(messageGateway).existsInRoom("r-kopi", "01JMSG9");
		willReturn(true).given(roomGateway).markRead("r-kopi", "01JDEWI", "01JMSG9");

		useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSG9"), presenter);

		then(chatPublisher).should().publish(ChatEvent.read("r-kopi", "01JDEWI", "01JMSG9"));
		then(presenter).should().present();
	}

	@Test
	void givenAnOlderOrRepeatedMessage_whenMarkingRead_thenDoesNotBroadcast(){
		willReturn(true).given(messageGateway).existsInRoom("r-kopi", "01JMSG3");
		willReturn(false).given(roomGateway).markRead("r-kopi", "01JDEWI", "01JMSG3");

		useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSG3"), presenter);

		then(chatPublisher).shouldHaveNoInteractions();
		then(presenter).should().present();
	}

	@Test
	void givenAMessageFromAnotherRoom_whenMarkingRead_thenRefuses(){
		willReturn(false).given(messageGateway).existsInRoom("r-kopi", "01JMSGLAIN");

		softly.thenThrownBy(() -> useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSGLAIN"),
				presenter)).isInstanceOf(NotFoundException.class);
		then(roomGateway).should(never()).markRead(anyString(), anyString(), anyString());
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void givenNoMessageId_whenMarkingRead_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", " "),
				presenter)).isInstanceOf(InvalidInputException.class);
		then(messageGateway).shouldHaveNoInteractions();
	}

	@Test
	void givenANonMember_whenMarkingRead_thenRefuses(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-kopi", "01JTAMU");

		softly.thenThrownBy(() -> useCase.execute(new MarkReadRequest("01JTAMU", "r-kopi", "01JMSG9"),
				presenter)).isInstanceOf(NotFoundException.class);
		then(messageGateway).shouldHaveNoInteractions();
		then(roomGateway).shouldHaveNoInteractions();
	}
}
