package org.example.chitchat.core.room.invite;

import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.InviteCode;
import org.example.chitchat.domain.room.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRegenerateInviteUseCaseTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private InviteCodeIssuer inviteCodeIssuer;
	@InjectMocks
	private DefaultRegenerateInviteUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomView> viewCaptor;

	@Test
	void replacesTheCodeForTheOwner(){
		RegenerateInvitePresenter presenter = mock(RegenerateInvitePresenter.class);
		given(roomGateway.findById("r-ronda")).willReturn(Optional.of(new Room("r-ronda", "Ronda", "01JPAKRT", "RNDA1AMA22", Instant.now())));
		given(inviteCodeIssuer.issue()).willReturn(new InviteCode("RNDABAR222"));
		given(roomGateway.save(any(Room.class))).willAnswer(invocation -> invocation.getArgument(0));

		useCase.execute(new RegenerateInviteRequest("01JPAKRT", "r-ronda"), presenter);

		then(presenter).should().present(viewCaptor.capture());
		assertThat(viewCaptor.getValue().inviteCode()).isEqualTo("RNDABAR222");
	}

	@Test
	void refusesAMemberWhoIsNotTheOwner(){
		given(roomGateway.findById("r-ronda")).willReturn(Optional.of(new Room("r-ronda", "Ronda", "01JPAKRT", "RNDA1AMA22", Instant.now())));

		assertThatThrownBy(() -> useCase.execute(new RegenerateInviteRequest("01JWARGA", "r-ronda"),
				mock(RegenerateInvitePresenter.class))).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).save(any(Room.class));
	}
}
