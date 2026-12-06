package org.example.chitchat.core.room.invite;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.room.InviteCode;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultRegenerateInviteUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private RoomMembership roomMembership;
	@Mock
	private InviteCodeIssuer inviteCodeIssuer;
	@Mock
	private RegenerateInvitePresenter presenter;
	@InjectMocks
	private DefaultRegenerateInviteUseCase useCase;
	@Captor
	private ArgumentCaptor<RoomView> viewCaptor;

	@Test
	void givenAnAdmin_whenRegeneratingTheInvite_thenReplacesTheCode(){
		willReturn(Optional.of(new Room("r-ronda", "Ronda", "01JPAKRT", "RNDA1AMA22", false, Instant.now(), null)))
				.given(roomGateway).findById("r-ronda");
		willReturn(Optional.of(member("01JPAKRT", MemberRole.ADMIN))).given(roomGateway).findMember("r-ronda", "01JPAKRT");
		willReturn(new InviteCode("RNDABAR222")).given(inviteCodeIssuer).issue();
		willAnswer(invocation -> invocation.getArgument(0)).given(roomGateway).save(any(Room.class));

		useCase.execute(new RegenerateInviteRequest("01JPAKRT", "r-ronda"), presenter);

		then(presenter).should().present(viewCaptor.capture());
		softly.then(viewCaptor.getValue().inviteCode()).isEqualTo("RNDABAR222");
	}

	@Test
	void givenAPlainMember_whenRegeneratingTheInvite_thenForbids(){
		willReturn(Optional.of(new Room("r-ronda", "Ronda", "01JPAKRT", "RNDA1AMA22", false, Instant.now(), null)))
				.given(roomGateway).findById("r-ronda");
		willReturn(Optional.of(member("01JWARGA", MemberRole.MEMBER))).given(roomGateway).findMember("r-ronda", "01JWARGA");

		softly.thenThrownBy(() -> useCase.execute(new RegenerateInviteRequest("01JWARGA", "r-ronda"),
				presenter)).isInstanceOf(ForbiddenException.class);
		then(roomGateway).should(never()).save(any(Room.class));
	}

	private static RoomMember member(String userId, MemberRole role){
		return new RoomMember(userId, userId.toLowerCase(), userId, Instant.now(), null, role);
	}
}
