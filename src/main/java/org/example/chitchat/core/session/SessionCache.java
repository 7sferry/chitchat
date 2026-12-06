package org.example.chitchat.core.session;

import org.example.chitchat.domain.session.UserSession;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface SessionCache{
	void remember(UserSession session);

	Optional<UserSession> find(String hashedRefreshToken);

	void forget(String hashedRefreshToken);

	void rememberAccessToken(String hashedRefreshToken, String accessToken);

	Optional<String> findAccessToken(String hashedRefreshToken);
}
