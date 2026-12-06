package org.example.chitchat.core.realtime.redeem;

import org.example.chitchat.domain.session.AccessGrant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RedeemTicketPresenter{
	void present(AccessGrant grant);

	void presentRejected();
}
