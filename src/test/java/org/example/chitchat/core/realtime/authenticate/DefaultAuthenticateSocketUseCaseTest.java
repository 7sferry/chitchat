package org.example.chitchat.core.realtime.authenticate;

import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultAuthenticateSocketUseCaseTest{
	private static final AuthPrincipal RANI = new AuthPrincipal("01JRANI", "rani", "Rani");

	private final TokenRevocation tokenRevocation = mock(TokenRevocation.class);
	private final DefaultAuthenticateSocketUseCase useCase = new DefaultAuthenticateSocketUseCase(tokenRevocation);

	@Test
	void aValidTokenAuthenticatesANewSocket(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		then(presenter).should().present(grant);
		then(presenter).shouldHaveNoMoreInteractions();
	}

	@Test
	void aFresherTokenOfTheSameUserRenewsTheSocket(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant fresh = new AccessGrant(RANI, "jti-rani-2", Instant.now().plusSeconds(900));

		useCase.execute(new AuthenticateSocketRequest("01JRANI", fresh), presenter);

		then(presenter).should().present(fresh);
	}

	@Test
	void anInvalidExpiredOrUnidentifiedTokenIsRefused(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant stale = new AccessGrant(RANI, "jti-rani-1", Instant.now().minusSeconds(1));
		AccessGrant withoutId = new AccessGrant(RANI, null, Instant.now().plusSeconds(900));

		assertThatThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, null), presenter))
				.isInstanceOf(UnauthorizedException.class);
		assertThatThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, stale), presenter))
				.isInstanceOf(UnauthorizedException.class);
		assertThatThrownBy(() -> useCase.execute(new AuthenticateSocketRequest(null, withoutId), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void anotherUsersTokenCannotTakeOverTheSocket(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant joko = new AccessGrant(new AuthPrincipal("01JJOKO", "joko", "Joko"), "jti-joko",
				Instant.now().plusSeconds(900));

		assertThatThrownBy(() -> useCase.execute(new AuthenticateSocketRequest("01JRANI", joko), presenter))
				.isInstanceOf(ForbiddenException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void aRevokedTokenIsRejectedBeforeTheSocketIsBound(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));
		given(tokenRevocation.isRevoked("jti-rani-1")).willReturn(true);

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		then(presenter).should().presentRevoked();
		then(presenter).shouldHaveNoMoreInteractions();
	}

	@Test
	void aTokenRevokedWhileBindingClosesTheSocketRightAfter(){
		AuthenticateSocketPresenter presenter = mock(AuthenticateSocketPresenter.class);
		AccessGrant grant = new AccessGrant(RANI, "jti-rani-1", Instant.now().plusSeconds(900));
		given(tokenRevocation.isRevoked("jti-rani-1")).willReturn(false, true);

		useCase.execute(new AuthenticateSocketRequest(null, grant), presenter);

		InOrder order = inOrder(presenter);
		order.verify(presenter).present(grant);
		order.verify(presenter).presentRevoked();
	}
}
