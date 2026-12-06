package org.example.chitchat.web.tools;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.example.chitchat.core.tools.AccessTokenReader;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;

import java.security.PublicKey;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public class JwtTokenParser implements AccessTokenReader{
	private final JwtParser parser;

	public JwtTokenParser(PublicKey publicKey){
		this.parser = Jwts.parser().verifyWith(publicKey).build();
	}

	@Override
	public Optional<AccessGrant> read(String token){
		if(token == null || token.isBlank()){
			return Optional.empty();
		}
		try{
			Claims claims = parser.parseSignedClaims(token).getPayload();
			String userId = claims.get(JwtTokenProcessor.USER_ID_CLAIM, String.class);
			String displayName = claims.get(JwtTokenProcessor.DISPLAY_NAME_CLAIM, String.class);
			if(userId == null || claims.getSubject() == null || displayName == null || claims.getExpiration() == null){
				return Optional.empty();
			}
			return Optional.of(new AccessGrant(new AuthPrincipal(userId, claims.getSubject(), displayName), claims.getId(),
					claims.getExpiration().toInstant()));
		} catch(JwtException | IllegalArgumentException e){
			return Optional.empty();
		}
	}
}
