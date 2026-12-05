package org.example.chitchat.core.tools;

import org.example.chitchat.domain.session.AuthPrincipal;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface TokenProcessor{
	String generateRefreshToken();

	String generateTicket();

	String hashToken(String token);

	String generateAccessToken(AuthPrincipal principal);

	long getAccessDurationInSeconds();

	long getRefreshDurationInSeconds();

	long getRotationDurationBeforeExpireInSeconds();
}
