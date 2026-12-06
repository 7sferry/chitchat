package org.example.chitchat.core.realtime.redeem;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.session.AccessGrant;

import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRedeemTicketUseCase implements RedeemTicketUseCase{
	private final CacheHandler cacheHandler;
	private final TokenRevocation tokenRevocation;

	@Override
	public void execute(RedeemTicketRequest request, RedeemTicketPresenter presenter){
		if(request == null || request.ticket() == null || request.ticket().isBlank()){
			presenter.presentRejected();
			return;
		}
		Instant now = Instant.now();
		Optional<AccessGrant> grant = cacheHandler.getAndDelete(CacheKey.TICKET + request.ticket(), AccessGrant.class)
				.filter(found -> found.principal() != null && found.tokenId() != null && !found.isExpired(now))
				.filter(found -> !tokenRevocation.isRevoked(found.tokenId()));
		grant.ifPresentOrElse(presenter::present, presenter::presentRejected);
	}
}
