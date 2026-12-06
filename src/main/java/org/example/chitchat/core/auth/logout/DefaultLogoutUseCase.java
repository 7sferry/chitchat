package org.example.chitchat.core.auth.logout;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.AccessTokenReader;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.session.AccessGrant;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultLogoutUseCase implements LogoutUseCase{
	private final SessionGateway sessionGateway;
	private final SessionCache sessionCache;
	private final TokenProcessor tokenProcessor;
	private final AccessTokenReader accessTokenReader;
	private final TokenRevocation tokenRevocation;

	@Override
	public void execute(LogoutRequest request, LogoutPresenter presenter){
		if(request == null){
			presenter.present();
			return;
		}
		Set<String> accessTokens = new LinkedHashSet<>();
		if(isPresent(request.refreshToken())){
			String hashedRefreshToken = tokenProcessor.hashToken(request.refreshToken());
			sessionCache.findAccessToken(hashedRefreshToken).ifPresent(accessTokens::add);
			sessionGateway.deleteById(hashedRefreshToken);
			sessionCache.forget(hashedRefreshToken);
		}
		if(isPresent(request.accessToken())){
			accessTokens.add(request.accessToken());
		}
		Instant now = Instant.now();
		accessTokens.stream()
				.map(accessTokenReader::read)
				.flatMap(Optional::stream)
				.filter(grant -> grant.tokenId() != null && !grant.isExpired(now))
				.forEach(grant -> revoke(grant, now));
		presenter.present();
	}

	private void revoke(AccessGrant grant, Instant now){
		tokenRevocation.revoke(grant.tokenId(), Duration.between(now, grant.expiresAt()));
	}

	private static boolean isPresent(String token){
		return token != null && !token.isBlank();
	}
}
