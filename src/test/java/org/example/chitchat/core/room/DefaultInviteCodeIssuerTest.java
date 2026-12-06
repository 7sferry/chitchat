package org.example.chitchat.core.room;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.tools.InviteCodeGenerator;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.room.InviteCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.times;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultInviteCodeIssuerTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private InviteCodeGenerator inviteCodeGenerator;
	@InjectMocks
	private DefaultInviteCodeIssuer issuer;

	@Test
	void givenAFreeCode_whenIssuing_thenReturnsIt(){
		willReturn("ABCDE12345").given(inviteCodeGenerator).generate();
		willReturn(false).given(roomGateway).existsByInviteCode("ABCDE12345");

		softly.then(issuer.issue()).isEqualTo(new InviteCode("ABCDE12345"));
	}

	@Test
	void givenACodeAlreadyInUse_whenIssuing_thenTriesTheNextOne(){
		willReturn("TAKEN23456", "FRESH23456").given(inviteCodeGenerator).generate();
		willReturn(true).given(roomGateway).existsByInviteCode("TAKEN23456");
		willReturn(false).given(roomGateway).existsByInviteCode("FRESH23456");

		softly.then(issuer.issue()).isEqualTo(new InviteCode("FRESH23456"));
	}

	@Test
	void givenEveryCodeIsTaken_whenIssuing_thenGivesUpAfterFiveTries(){
		willReturn("TAKEN23456").given(inviteCodeGenerator).generate();
		willReturn(true).given(roomGateway).existsByInviteCode("TAKEN23456");

		softly.thenThrownBy(() -> issuer.issue()).isInstanceOf(ConflictException.class);
		then(roomGateway).should(times(5)).existsByInviteCode(anyString());
	}
}
