package org.example.chitchat.core.realtime.ticket;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;

import java.time.Duration;
import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultIssueTicketUseCase implements IssueTicketUseCase{
	private final CacheHandler cacheHandler;
	private final TokenProcessor tokenProcessor;
	private final TokenRevocation tokenRevocation;
	private final long ticketDurationInSeconds;

	@Override
	public void execute(IssueTicketRequest request, IssueTicketPresenter presenter){
		AccessGrant grant = request == null ? null : request.grant();
		if(grant == null || grant.principal() == null || grant.tokenId() == null || grant.isExpired(Instant.now())){
			throw new UnauthorizedException("Access token is invalid or has expired");
		}
		if(tokenRevocation.isRevoked(grant.tokenId())){
			throw new UnauthorizedException("Access token has been revoked");
		}
		String ticket = tokenProcessor.generateTicket();
		cacheHandler.set(CacheKey.TICKET + ticket, grant, Duration.ofSeconds(ticketDurationInSeconds));
		presenter.present(new IssueTicketResponse(ticket, ticketDurationInSeconds));
	}
}
