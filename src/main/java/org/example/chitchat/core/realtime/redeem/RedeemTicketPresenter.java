package org.example.chitchat.core.realtime.redeem;

import org.example.chitchat.domain.session.AuthPrincipal;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RedeemTicketPresenter{
	void present(AuthPrincipal principal);

	void presentRejected();
}
