package org.example.chitchat.core.realtime.redeem;

import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultRedeemTicketUseCaseTest{
	private static final AuthPrincipal HENDRA = new AuthPrincipal("01JHENDRA", "hendra", "Hendra");

	private final CacheHandler cacheHandler = mock(CacheHandler.class);
	private final TokenRevocation tokenRevocation = mock(TokenRevocation.class);
	private final DefaultRedeemTicketUseCase useCase = new DefaultRedeemTicketUseCase(cacheHandler, tokenRevocation);

	@Test
	void aValidTicketYieldsItsGrantOnce(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		AccessGrant grant = new AccessGrant(HENDRA, "jti-hendra", Instant.now().plusSeconds(600));
		given(cacheHandler.getAndDelete(CacheKey.TICKET + "t-1", AccessGrant.class)).willReturn(Optional.of(grant));

		useCase.execute(new RedeemTicketRequest("t-1"), presenter);

		then(presenter).should().present(grant);
	}

	@Test
	void aMissingOrUnknownTicketIsRejected(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		given(cacheHandler.getAndDelete(CacheKey.TICKET + "used", AccessGrant.class)).willReturn(Optional.empty());

		useCase.execute(new RedeemTicketRequest(null), presenter);
		useCase.execute(new RedeemTicketRequest("used"), presenter);

		then(presenter).should(times(2)).presentRejected();
	}

	@Test
	void aGrantThatExpiredWhileWaitingIsRejected(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		AccessGrant late = new AccessGrant(HENDRA, "jti-hendra", Instant.now().minusSeconds(1));
		given(cacheHandler.getAndDelete(CacheKey.TICKET + "t-2", AccessGrant.class)).willReturn(Optional.of(late));

		useCase.execute(new RedeemTicketRequest("t-2"), presenter);

		then(presenter).should().presentRejected();
	}

	@Test
	void aTicketIssuedBeforeLogoutIsRejectedAfterIt(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		AccessGrant grant = new AccessGrant(HENDRA, "jti-hendra", Instant.now().plusSeconds(600));
		given(cacheHandler.getAndDelete(CacheKey.TICKET + "t-3", AccessGrant.class)).willReturn(Optional.of(grant));
		given(tokenRevocation.isRevoked("jti-hendra")).willReturn(true);

		useCase.execute(new RedeemTicketRequest("t-3"), presenter);

		then(presenter).should().presentRejected();
	}
}
