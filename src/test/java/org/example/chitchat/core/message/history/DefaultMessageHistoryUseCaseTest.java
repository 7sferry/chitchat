package org.example.chitchat.core.message.history;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultMessageHistoryUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private MessageHistoryPresenter presenter;
	@InjectMocks
	private DefaultMessageHistoryUseCase useCase;
	@Captor
	private ArgumentCaptor<MessageHistoryResponse> responseCaptor;

	@Test
	void givenMoreMessagesThanAPage_whenLoadingTheLatest_thenReturnsThemOldestFirstAndFlagsMore(){
		ChatMessage third = new ChatMessage("03", "r-x", "u", "u", "U", "tiga", Instant.now(), "c-03", MessageKind.TEXT);
		ChatMessage second = new ChatMessage("02", "r-x", "u", "u", "U", "dua", Instant.now(), "c-02", MessageKind.TEXT);
		ChatMessage first = new ChatMessage("01", "r-x", "u", "u", "U", "satu", Instant.now(), "c-01", MessageKind.TEXT);
		willReturn(List.of(third, second, first)).given(messageGateway).findLatest("r-x", 3);

		useCase.execute(new MessageHistoryRequest("01JUSER", "r-x", null, 2), presenter);

		then(roomMembership).should().requireMember("r-x", "01JUSER");
		then(presenter).should().present(responseCaptor.capture());
		softly.then(responseCaptor.getValue().messages()).containsExactly(second, third);
		softly.then(responseCaptor.getValue().hasMore()).isTrue();
	}

	@Test
	void givenACursorAndAnOversizedLimit_whenPagingBack_thenReadsBeforeTheCursorWithAClampedLimit(){
		ChatMessage older = new ChatMessage("05", "r-y", "u", "u", "U", "lama", Instant.now(), "c-05", MessageKind.TEXT);
		willReturn(List.of(older)).given(messageGateway).findBefore("r-y", "09", DefaultMessageHistoryUseCase.MAX_LIMIT + 1);

		useCase.execute(new MessageHistoryRequest("01JUSER", "r-y", "09", 5000), presenter);

		then(presenter).should().present(responseCaptor.capture());
		softly.then(responseCaptor.getValue().messages()).containsExactly(older);
		softly.then(responseCaptor.getValue().hasMore()).isFalse();
	}
}
