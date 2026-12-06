package org.example.chitchat.core.realtime.ticket;

import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultIssueTicketUseCaseTest{
	private static final AuthPrincipal PUTRI = new AuthPrincipal("01JPUTRI", "putri", "Putri");

	private final CacheHandler cacheHandler = mock(CacheHandler.class);
	private final TokenProcessor tokenProcessor = mock(TokenProcessor.class);
	private final TokenRevocation tokenRevocation = mock(TokenRevocation.class);
	private final DefaultIssueTicketUseCase useCase = new DefaultIssueTicketUseCase(cacheHandler, tokenProcessor,
			tokenRevocation, 30);

	@Test
	void storesTheAccessGrantUnderAShortLivedTicket(){
		IssueTicketPresenter presenter = mock(IssueTicketPresenter.class);
		AccessGrant grant = new AccessGrant(PUTRI, "jti-putri", Instant.now().plusSeconds(600));
		given(tokenProcessor.generateTicket()).willReturn("ticket-putri");

		useCase.execute(new IssueTicketRequest(grant), presenter);

		then(cacheHandler).should().set(CacheKey.TICKET + "ticket-putri", grant, Duration.ofSeconds(30));
		then(presenter).should().present(new IssueTicketResponse("ticket-putri", 30));
	}

	@Test
	void refusesAMissingExpiredOrUnidentifiedToken(){
		AccessGrant expired = new AccessGrant(PUTRI, "jti-putri", Instant.now().minusSeconds(1));
		AccessGrant withoutId = new AccessGrant(PUTRI, null, Instant.now().plusSeconds(600));

		assertThatThrownBy(() -> useCase.execute(new IssueTicketRequest(null), mock(IssueTicketPresenter.class)))
				.isInstanceOf(UnauthorizedException.class);
		assertThatThrownBy(() -> useCase.execute(new IssueTicketRequest(expired), mock(IssueTicketPresenter.class)))
				.isInstanceOf(UnauthorizedException.class);
		assertThatThrownBy(() -> useCase.execute(new IssueTicketRequest(withoutId), mock(IssueTicketPresenter.class)))
				.isInstanceOf(UnauthorizedException.class);
		then(cacheHandler).shouldHaveNoInteractions();
	}

	@Test
	void refusesALoggedOutToken(){
		AccessGrant grant = new AccessGrant(PUTRI, "jti-putri", Instant.now().plusSeconds(600));
		given(tokenRevocation.isRevoked("jti-putri")).willReturn(true);

		assertThatThrownBy(() -> useCase.execute(new IssueTicketRequest(grant), mock(IssueTicketPresenter.class)))
				.isInstanceOf(UnauthorizedException.class);
		then(cacheHandler).shouldHaveNoInteractions();
	}
}
