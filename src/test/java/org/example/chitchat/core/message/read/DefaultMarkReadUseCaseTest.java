package org.example.chitchat.core.message.read;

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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultMarkReadUseCaseTest{
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private ChatPublisher chatPublisher;
	@InjectMocks
	private DefaultMarkReadUseCase useCase;

	@Test
	void movesTheCursorForwardAndBroadcastsIt(){
		MarkReadPresenter presenter = mock(MarkReadPresenter.class);
		given(messageGateway.existsInRoom("r-kopi", "01JMSG9")).willReturn(true);
		given(roomGateway.markRead("r-kopi", "01JDEWI", "01JMSG9")).willReturn(true);

		useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSG9"), presenter);

		then(chatPublisher).should().publish(ChatEvent.read("r-kopi", "01JDEWI", "01JMSG9"));
		then(presenter).should().present();
	}

	@Test
	void anOlderOrRepeatedCursorIsNotBroadcast(){
		MarkReadPresenter presenter = mock(MarkReadPresenter.class);
		given(messageGateway.existsInRoom("r-kopi", "01JMSG3")).willReturn(true);
		given(roomGateway.markRead("r-kopi", "01JDEWI", "01JMSG3")).willReturn(false);

		useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSG3"), presenter);

		then(chatPublisher).shouldHaveNoInteractions();
		then(presenter).should().present();
	}

	@Test
	void refusesAMessageFromAnotherRoom(){
		given(messageGateway.existsInRoom("r-kopi", "01JMSGLAIN")).willReturn(false);

		assertThatThrownBy(() -> useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", "01JMSGLAIN"),
				mock(MarkReadPresenter.class))).isInstanceOf(NotFoundException.class);
		then(roomGateway).should(never()).markRead(anyString(), anyString(), anyString());
		then(chatPublisher).shouldHaveNoInteractions();
	}

	@Test
	void requiresAMessageId(){
		assertThatThrownBy(() -> useCase.execute(new MarkReadRequest("01JDEWI", "r-kopi", " "),
				mock(MarkReadPresenter.class))).isInstanceOf(InvalidInputException.class);
		then(messageGateway).shouldHaveNoInteractions();
	}

	@Test
	void refusesANonMember(){
		willThrow(new NotFoundException("Room not found")).given(roomMembership).requireMember("r-kopi", "01JTAMU");

		assertThatThrownBy(() -> useCase.execute(new MarkReadRequest("01JTAMU", "r-kopi", "01JMSG9"),
				mock(MarkReadPresenter.class))).isInstanceOf(NotFoundException.class);
		then(messageGateway).shouldHaveNoInteractions();
		then(roomGateway).shouldHaveNoInteractions();
	}
}
