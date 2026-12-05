package org.example.chitchat.core.session;

import org.example.chitchat.domain.session.UserSession;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface SessionGateway{
	UserSession save(UserSession session);

	Optional<UserSession> findById(String id);

	void deleteById(String id);
}
