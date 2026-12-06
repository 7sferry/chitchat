package org.example.chitchat.domain.session;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record AccessGrant(AuthPrincipal principal, String tokenId, Instant expiresAt){

	public boolean isExpired(Instant now){
		return expiresAt == null || !now.isBefore(expiresAt);
	}
}
