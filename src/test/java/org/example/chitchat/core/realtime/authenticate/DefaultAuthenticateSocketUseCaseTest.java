package org.example.chitchat.core.realtime.authenticate;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.inOrder;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultAuthenticateSocketUseCaseTest{
	private static final AuthPrincipal RANI = new AuthPrincipal("01JRANI", "rani", "Rani");

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private TokenRevocation tokenRevocation;
	@Mock
	private AuthenticateSocketPresenter presenter;
	@InjectMocks
	private DefaultAuthenticateSocketUseCase useCase;

	@Test
	void givenAValidToken_whenAuthenticatingANewSocket_thenPresentsItsGrant(){
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		then(presenter).should().present(grant);
		then(presenter).shouldHaveNoMoreInteractions();
	}

	@Test
	void givenAFresherTokenOfTheSameUser_whenAuthenticating_thenRenewsTheSocket(){
		AccessGrant fresh = new AccessGrant(RANI, "jti-rani-2", Instant.now().plusSeconds(900));

		useCase.execute(new AuthenticateSocketRequest("01JRANI", fresh), presenter);

		then(presenter).should().present(fresh);
	}

	@Test
	void givenAnInvalidExpiredOrUnidentifiedToken_whenAuthenticating_thenRefuses(){
		AccessGrant stale = new AccessGrant(RANI, "jti-rani-1", Instant.now().minusSeconds(1));
		AccessGrant withoutId = new AccessGrant(RANI, null, Instant.now().plusSeconds(900));

		softly.thenThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, null), presenter))
				.isInstanceOf(UnauthorizedException.class);
		softly.thenThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, stale), presenter))
				.isInstanceOf(UnauthorizedException.class);
		softly.thenThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, withoutId), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenAnotherUsersToken_whenAuthenticating_thenForbids(){
		AccessGrant joko = new AccessGrant(new AuthPrincipal("01JJOKO", "joko", "Joko"), "jti-joko",
				Instant.now().plusSeconds(900));

		softly.thenThrownBy(() -> useCase.execute(new AuthenticateSocketRequest("01JRANI", joko), presenter))
				.isInstanceOf(ForbiddenException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenARevokedToken_whenAuthenticating_thenRejectsBeforeBinding(){
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));
		willReturn(true).given(tokenRevocation).isRevoked("jti-rani-1");

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		then(presenter).should().presentRevoked();
		then(presenter).shouldHaveNoMoreInteractions();
	}

	@Test
	void givenATokenRevokedWhileBinding_whenAuthenticating_thenClosesTheSocketRightAfter(){
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));
		willReturn(false, true).given(tokenRevocation).isRevoked("jti-rani-1");

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		InOrder order = inOrder(presenter);
		order.verify(presenter).present(grant);
		order.verify(presenter).presentRevoked();
	}
}
