package org.example.chitchat.web.tools;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.example.chitchat.domain.session.AuthPrincipal;

import java.security.PublicKey;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public class JwtTokenParser{
	private final JwtParser parser;

	public JwtTokenParser(PublicKey publicKey){
		this.parser = Jwts.parser().verifyWith(publicKey).build();
	}

	public Optional<AuthPrincipal> parse(String token){
		if(token == null || token.isBlank()){
			return Optional.empty();
		}
		try{
			Claims claims = parser.parseSignedClaims(token).getPayload();
			String userId = claims.get(JwtTokenProcessor.USER_ID_CLAIM, String.class);
			String displayName = claims.get(JwtTokenProcessor.DISPLAY_NAME_CLAIM, String.class);
			if(userId == null || claims.getSubject() == null || displayName == null){
				return Optional.empty();
			}
			return Optional.of(new AuthPrincipal(userId, claims.getSubject(), displayName));
		} catch(JwtException | IllegalArgumentException e){
			return Optional.empty();
		}
	}
}
