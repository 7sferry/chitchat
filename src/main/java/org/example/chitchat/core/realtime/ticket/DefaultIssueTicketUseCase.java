package org.example.chitchat.core.realtime.ticket;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.domain.common.exception.UnauthorizedException;

import java.time.Duration;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultIssueTicketUseCase implements IssueTicketUseCase{
	private final CacheHandler cacheHandler;
	private final TokenProcessor tokenProcessor;
	private final long ticketDurationInSeconds;

	@Override
	public void execute(IssueTicketRequest request, IssueTicketPresenter presenter){
		if(request == null || request.principal() == null){
			throw new UnauthorizedException("Authentication is required");
		}
		String ticket = tokenProcessor.generateTicket();
		cacheHandler.set(CacheKey.TICKET + ticket, request.principal(), Duration.ofSeconds(ticketDurationInSeconds));
		presenter.present(new IssueTicketResponse(ticket, ticketDurationInSeconds));
	}
}
