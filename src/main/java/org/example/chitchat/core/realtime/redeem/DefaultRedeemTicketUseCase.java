package org.example.chitchat.core.realtime.redeem;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.domain.session.AuthPrincipal;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRedeemTicketUseCase implements RedeemTicketUseCase{
	private final CacheHandler cacheHandler;

	@Override
	public void execute(RedeemTicketRequest request, RedeemTicketPresenter presenter){
		if(request == null || request.ticket() == null || request.ticket().isBlank()){
			presenter.presentRejected();
			return;
		}
		Optional<AuthPrincipal> principal = cacheHandler.getAndDelete(CacheKey.TICKET + request.ticket(), AuthPrincipal.class);
		principal.ifPresentOrElse(presenter::present, presenter::presentRejected);
	}
}
