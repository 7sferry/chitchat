package org.example.chitchat.core.auth.refresh;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RefreshPresenter{
	void presentToken(RefreshResponse response);

	void presentRotatedToken(RefreshResponse response);

	void presentUnauthorized();
}
