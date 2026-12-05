package org.example.chitchat.core.auth.refresh;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.domain.session.UserSession;
import org.example.chitchat.domain.user.User;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRefreshUseCase implements RefreshUseCase{
	private final UserGateway userGateway;
	private final SessionGateway sessionGateway;
	private final SessionCache sessionCache;
	private final CacheHandler cacheHandler;
	private final TokenProcessor tokenProcessor;

	@Override
	public void execute(RefreshRequest request, RefreshPresenter presenter){
		if(request == null || request.refreshToken() == null || request.refreshToken().isBlank()){
			presenter.presentUnauthorized();
			return;
		}
		String hashedRefreshToken = tokenProcessor.hashToken(request.refreshToken());
		Optional<RefreshResponse> rotated = cacheHandler.get(CacheKey.ROTATED + hashedRefreshToken, RefreshResponse.class);
		if(rotated.isPresent()){
			presenter.presentRotatedToken(rotated.get());
			return;
		}
		Instant now = Instant.now();
		Optional<UserSession> session = sessionCache.find(hashedRefreshToken)
				.filter(found -> !found.isExpired(now));
		if(session.isEmpty()){
			presenter.presentUnauthorized();
			return;
		}
		Optional<User> user = userGateway.findById(session.get().userId());
		if(user.isEmpty()){
			presenter.presentUnauthorized();
			return;
		}
		if(isRotationDue(session.get(), now) && acquireRotation(hashedRefreshToken)){
			RefreshResponse response = rotate(session.get(), user.get(), now);
			cacheHandler.set(CacheKey.ROTATED + hashedRefreshToken, response,
					Duration.ofSeconds(CacheKey.ROTATION_GRACE_SECONDS));
			presenter.presentRotatedToken(response);
			return;
		}
		String accessToken = sessionCache.findAccessToken(hashedRefreshToken)
				.orElseGet(() -> {
					String generated = tokenProcessor.generateAccessToken(AuthPrincipal.of(user.get()));
					sessionCache.rememberAccessToken(hashedRefreshToken, generated);
					return generated;
				});
		presenter.presentToken(new RefreshResponse(accessToken, null));
	}

	private boolean isRotationDue(UserSession session, Instant now){
		Instant rotationTime = session.expirationTime().minusSeconds(tokenProcessor.getRotationDurationBeforeExpireInSeconds());
		return now.isAfter(rotationTime);
	}

	private boolean acquireRotation(String hashedRefreshToken){
		return cacheHandler.setIfAbsent(CacheKey.ROTATING + hashedRefreshToken, "1",
				Duration.ofSeconds(CacheKey.ROTATION_LOCK_SECONDS));
	}

	private RefreshResponse rotate(UserSession current, User user, Instant now){
		sessionCache.forget(current.id());
		UserSession graced = sessionGateway.save(current.expireAt(now.plusSeconds(CacheKey.ROTATION_GRACE_SECONDS)));
		sessionCache.remember(graced);
		String newRefreshToken = tokenProcessor.generateRefreshToken();
		String newHashedRefreshToken = tokenProcessor.hashToken(newRefreshToken);
		UserSession newSession = sessionGateway.save(UserSession.create(newHashedRefreshToken, user.id(),
				now.plusSeconds(tokenProcessor.getRefreshDurationInSeconds())));
		sessionCache.remember(newSession);
		String accessToken = tokenProcessor.generateAccessToken(AuthPrincipal.of(user));
		sessionCache.rememberAccessToken(newHashedRefreshToken, accessToken);
		return new RefreshResponse(accessToken, newRefreshToken);
	}
}
