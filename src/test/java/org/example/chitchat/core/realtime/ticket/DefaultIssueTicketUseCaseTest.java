package org.example.chitchat.core.realtime.ticket;

import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class DefaultIssueTicketUseCaseTest{

	@Test
	void storesThePrincipalUnderAShortLivedTicket(){
		CacheHandler cacheHandler = mock(CacheHandler.class);
		TokenProcessor tokenProcessor = mock(TokenProcessor.class);
		IssueTicketPresenter presenter = mock(IssueTicketPresenter.class);
		DefaultIssueTicketUseCase useCase = new DefaultIssueTicketUseCase(cacheHandler, tokenProcessor, 30);
		AuthPrincipal putri = new AuthPrincipal("01JPUTRI", "putri", "Putri");
		given(tokenProcessor.generateTicket()).willReturn("ticket-putri");

		useCase.execute(new IssueTicketRequest(putri), presenter);

		then(cacheHandler).should().set(CacheKey.TICKET + "ticket-putri", putri, Duration.ofSeconds(30));
		then(presenter).should().present(new IssueTicketResponse("ticket-putri", 30));
	}

	@Test
	void requiresAPrincipal(){
		DefaultIssueTicketUseCase useCase = new DefaultIssueTicketUseCase(mock(CacheHandler.class),
				mock(TokenProcessor.class), 30);

		assertThatThrownBy(() -> useCase.execute(new IssueTicketRequest(null), mock(IssueTicketPresenter.class)))
				.isInstanceOf(UnauthorizedException.class);
	}
}
