package org.example.chitchat.core.session;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.domain.session.UserSession;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class SessionCache{
	private final SessionGateway gateway;
	private final CacheHandler cacheHandler;
	private final TokenProcessor tokenProcessor;

	public void remember(UserSession session){
		long remainingSeconds = Duration.between(Instant.now(), session.expirationTime()).getSeconds();
		if(remainingSeconds <= 0){
			return;
		}
		cacheHandler.set(CacheKey.SESSION + session.id(), session,
				Duration.ofSeconds(Math.min(remainingSeconds, CacheKey.SESSION_CACHE_MAX_SECONDS)));
	}

	public Optional<UserSession> find(String hashedRefreshToken){
		Optional<UserSession> cached = cacheHandler.get(CacheKey.SESSION + hashedRefreshToken, UserSession.class);
		if(cached.isPresent()){
			return cached;
		}
		Optional<UserSession> stored = gateway.findById(hashedRefreshToken);
		stored.ifPresent(this::remember);
		return stored;
	}

	public void forget(String hashedRefreshToken){
		cacheHandler.delete(CacheKey.SESSION + hashedRefreshToken);
		cacheHandler.delete(CacheKey.ACCESS + hashedRefreshToken);
	}

	public void rememberAccessToken(String hashedRefreshToken, String accessToken){
		long seconds = tokenProcessor.getAccessDurationInSeconds() - CacheKey.ACCESS_CACHE_EARLY_EXPIRY_SECONDS;
		if(seconds > 0){
			cacheHandler.set(CacheKey.ACCESS + hashedRefreshToken, accessToken, Duration.ofSeconds(seconds));
		}
	}

	public Optional<String> findAccessToken(String hashedRefreshToken){
		return cacheHandler.get(CacheKey.ACCESS + hashedRefreshToken);
	}
}
