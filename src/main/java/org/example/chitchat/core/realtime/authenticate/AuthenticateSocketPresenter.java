package org.example.chitchat.core.realtime.authenticate;

import org.example.chitchat.domain.session.AccessGrant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface AuthenticateSocketPresenter{
	void present(AccessGrant grant);

	void presentRevoked();
}
