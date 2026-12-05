package org.example.chitchat.web.auth;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.auth.refresh.RefreshPresenter;
import org.example.chitchat.core.auth.refresh.RefreshResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Getter
@RequiredArgsConstructor
public class WebRefreshPresenter implements RefreshPresenter{
	private final HttpServletResponse servletResponse;
	private final RefreshCookieFactory cookieFactory;

	private ResponseEntity<?> responseEntity;

	@Override
	public void presentToken(RefreshResponse response){
		responseEntity = ResponseEntity.ok(new AccessTokenResponse(response.accessToken()));
	}

	@Override
	public void presentRotatedToken(RefreshResponse response){
		servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.create(response.refreshToken()));
		responseEntity = ResponseEntity.ok(new AccessTokenResponse(response.accessToken()));
	}

	@Override
	public void presentUnauthorized(){
		servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.clear());
		responseEntity = ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Session expired"));
	}
}
