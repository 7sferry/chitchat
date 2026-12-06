package org.example.chitchat.core.realtime.ticket;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultIssueTicketUseCaseTest{
	private static final AuthPrincipal PUTRI = new AuthPrincipal("01JPUTRI", "putri", "Putri");

	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private CacheHandler cacheHandler;
	@Mock
	private TokenProcessor tokenProcessor;
	@Mock
	private TokenRevocation tokenRevocation;
	@Mock
	private IssueTicketPresenter presenter;
	private DefaultIssueTicketUseCase useCase;

	@BeforeEach
	void givenATicketLifetimeOf30Seconds(){
		useCase = new DefaultIssueTicketUseCase(cacheHandler, tokenProcessor, tokenRevocation, 30);
	}

	@Test
	void givenAValidAccessToken_whenIssuingATicket_thenStoresItsGrantUnderAShortLivedTicket(){
		AccessGrant grant = new AccessGrant(PUTRI, "jti-putri", Instant.now().plusSeconds(600));
		willReturn("ticket-putri").given(tokenProcessor).generateTicket();

		useCase.execute(new IssueTicketRequest(grant), presenter);

		then(cacheHandler).should().set(CacheKey.TICKET + "ticket-putri", grant, Duration.ofSeconds(30));
		then(presenter).should().present(new IssueTicketResponse("ticket-putri", 30));
	}

	@Test
	void givenAMissingExpiredOrUnidentifiedToken_whenIssuingATicket_thenRefuses(){
		AccessGrant expired = new AccessGrant(PUTRI, "jti-putri", Instant.now().minusSeconds(1));
		AccessGrant withoutId = new AccessGrant(PUTRI, null, Instant.now().plusSeconds(600));

		softly.thenThrownBy(() -> useCase.execute(new IssueTicketRequest(null), presenter))
				.isInstanceOf(UnauthorizedException.class);
		softly.thenThrownBy(() -> useCase.execute(new IssueTicketRequest(expired), presenter))
				.isInstanceOf(UnauthorizedException.class);
		softly.thenThrownBy(() -> useCase.execute(new IssueTicketRequest(withoutId), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(cacheHandler).shouldHaveNoInteractions();
	}

	@Test
	void givenALoggedOutToken_whenIssuingATicket_thenRefuses(){
		AccessGrant grant = new AccessGrant(PUTRI, "jti-putri", Instant.now().plusSeconds(600));
		willReturn(true).given(tokenRevocation).isRevoked("jti-putri");

		softly.thenThrownBy(() -> useCase.execute(new IssueTicketRequest(grant), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(cacheHandler).shouldHaveNoInteractions();
	}
}
