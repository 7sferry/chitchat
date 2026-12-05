package org.example.chitchat.web.auth;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.web.config.TokenProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class RefreshCookieFactory{
	public static final String COOKIE_NAME = "refresh_token";

	private final TokenProperties properties;

	public String create(String refreshToken){
		return build(refreshToken, properties.refreshDurationInSeconds());
	}

	public String clear(){
		return build("", 0);
	}

	private String build(String value, long maxAge){
		return ResponseCookie.from(COOKIE_NAME, value)
				.httpOnly(true)
				.secure(properties.cookieSecure())
				.path(properties.cookiePath())
				.maxAge(maxAge)
				.sameSite("Lax")
				.build()
				.toString();
	}
}
