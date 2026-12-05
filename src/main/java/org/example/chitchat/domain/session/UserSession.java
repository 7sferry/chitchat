package org.example.chitchat.domain.session;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record UserSession(String id, String userId, Instant expirationTime){

	public static UserSession create(String hashedRefreshToken, String userId, Instant expirationTime){
		return new UserSession(hashedRefreshToken, userId, expirationTime);
	}

	public boolean isExpired(Instant now){
		return !now.isBefore(expirationTime);
	}

	public UserSession expireAt(Instant newExpirationTime){
		return new UserSession(id, userId, newExpirationTime);
	}
}
