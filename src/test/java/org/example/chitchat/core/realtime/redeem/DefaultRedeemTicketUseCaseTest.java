package org.example.chitchat.core.realtime.redeem;

import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.times;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRedeemTicketUseCaseTest{
	private static final AuthPrincipal HENDRA = new AuthPrincipal("01JHENDRA", "hendra", "Hendra");

	@Mock
	private CacheHandler cacheHandler;
	@Mock
	private TokenRevocation tokenRevocation;
	@Mock
	private RedeemTicketPresenter presenter;
	@InjectMocks
	private DefaultRedeemTicketUseCase useCase;

	@Test
	void givenAValidTicket_whenRedeemed_thenYieldsItsGrantOnce(){
		AccessGrant grant = new AccessGrant(HENDRA, "jti-hendra", Instant.now().plusSeconds(600));
		willReturn(Optional.of(grant)).given(cacheHandler).getAndDelete(CacheKey.TICKET + "t-1", AccessGrant.class);

		useCase.execute(new RedeemTicketRequest("t-1"), presenter);

		then(presenter).should().present(grant);
	}

	@Test
	void givenAMissingOrUnknownTicket_whenRedeemed_thenRejects(){
		willReturn(Optional.empty()).given(cacheHandler).getAndDelete(CacheKey.TICKET + "used", AccessGrant.class);

		useCase.execute(new RedeemTicketRequest(null), presenter);
		useCase.execute(new RedeemTicketRequest("used"), presenter);

		then(presenter).should(times(2)).presentRejected();
	}

	@Test
	void givenAGrantThatExpiredWhileWaiting_whenRedeemed_thenRejects(){
		AccessGrant late = new AccessGrant(HENDRA, "jti-hendra", Instant.now().minusSeconds(1));
		willReturn(Optional.of(late)).given(cacheHandler).getAndDelete(CacheKey.TICKET + "t-2", AccessGrant.class);

		useCase.execute(new RedeemTicketRequest("t-2"), presenter);

		then(presenter).should().presentRejected();
	}

	@Test
	void givenATicketIssuedBeforeLogout_whenRedeemedAfterIt_thenRejects(){
		AccessGrant grant = new AccessGrant(HENDRA, "jti-hendra", Instant.now().plusSeconds(600));
		willReturn(Optional.of(grant)).given(cacheHandler).getAndDelete(CacheKey.TICKET + "t-3", AccessGrant.class);
		willReturn(true).given(tokenRevocation).isRevoked("jti-hendra");

		useCase.execute(new RedeemTicketRequest("t-3"), presenter);

		then(presenter).should().presentRejected();
	}
}
