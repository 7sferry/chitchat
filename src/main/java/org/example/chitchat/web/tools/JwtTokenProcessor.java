package org.example.chitchat.web.tools;

import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.domain.session.AuthPrincipal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class JwtTokenProcessor implements TokenProcessor{
	public static final String USER_ID_CLAIM = "userId";
	public static final String DISPLAY_NAME_CLAIM = "displayName";
	private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final SecureRandom RANDOM = new SecureRandom();

	private final PrivateKey privateKey;
	private final long accessDurationInSeconds;
	private final long refreshDurationInSeconds;
	private final long rotationDurationBeforeExpireInSeconds;

	@Override
	public String generateRefreshToken(){
		return randomToken();
	}

	@Override
	public String generateTicket(){
		return randomToken();
	}

	@SneakyThrows
	@Override
	public String hashToken(String token){
		byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
		return ENCODER.encodeToString(digest);
	}

	@Override
	public String generateAccessToken(AuthPrincipal principal){
		long now = System.currentTimeMillis();
		return Jwts.builder()
				.id(UUID.randomUUID().toString())
				.subject(principal.username())
				.claim(USER_ID_CLAIM, principal.userId())
				.claim(DISPLAY_NAME_CLAIM, principal.displayName())
				.issuedAt(new Date(now))
				.expiration(new Date(now + accessDurationInSeconds * 1000L))
				.signWith(privateKey)
				.compact();
	}

	@Override
	public long getAccessDurationInSeconds(){
		return accessDurationInSeconds;
	}

	@Override
	public long getRefreshDurationInSeconds(){
		return refreshDurationInSeconds;
	}

	@Override
	public long getRotationDurationBeforeExpireInSeconds(){
		return rotationDurationBeforeExpireInSeconds;
	}

	private static String randomToken(){
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return ENCODER.encodeToString(bytes);
	}
}
