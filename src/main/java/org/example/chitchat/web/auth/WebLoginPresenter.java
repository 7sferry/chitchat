package org.example.chitchat.web.auth;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.auth.login.LoginPresenter;
import org.example.chitchat.core.auth.login.LoginResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Getter
@RequiredArgsConstructor
public class WebLoginPresenter implements LoginPresenter{
	private final HttpServletResponse servletResponse;
	private final RefreshCookieFactory cookieFactory;

	private ResponseEntity<AccessTokenResponse> responseEntity;

	@Override
	public void present(LoginResponse response){
		servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.create(response.refreshToken()));
		responseEntity = ResponseEntity.ok(new AccessTokenResponse(response.accessToken()));
	}
}
