package org.example.chitchat.web.auth;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.auth.login.LoginRequest;
import org.example.chitchat.core.auth.login.LoginUseCase;
import org.example.chitchat.core.auth.logout.LogoutRequest;
import org.example.chitchat.core.auth.logout.LogoutUseCase;
import org.example.chitchat.core.auth.refresh.RefreshRequest;
import org.example.chitchat.core.auth.refresh.RefreshUseCase;
import org.example.chitchat.core.auth.register.RegisterRequest;
import org.example.chitchat.core.auth.register.RegisterResponse;
import org.example.chitchat.core.auth.register.RegisterUseCase;
import org.example.chitchat.web.config.JwtAuthenticationFilter;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController{
	private final RegisterUseCase registerUseCase;
	private final LoginUseCase loginUseCase;
	private final RefreshUseCase refreshUseCase;
	private final LogoutUseCase logoutUseCase;
	private final RefreshCookieFactory cookieFactory;

	@PostMapping("/register")
	public ResponseEntity<RegisterResponse> register(@RequestBody RegisterRequest request){
		ResponseHolder<RegisterResponse> holder = new ResponseHolder<>();
		registerUseCase.execute(request, holder::set);
		return ResponseEntity.status(HttpStatus.CREATED).body(holder.get());
	}

	@Transactional
	@PostMapping("/login")
	public ResponseEntity<AccessTokenResponse> login(@RequestBody LoginRequest request, HttpServletResponse response){
		WebLoginPresenter presenter = new WebLoginPresenter(response, cookieFactory);
		loginUseCase.execute(request, presenter);
		return presenter.getResponseEntity();
	}

	@Transactional
	@PostMapping("/refresh")
	public ResponseEntity<?> refresh(@CookieValue(value = RefreshCookieFactory.COOKIE_NAME, required = false) String refreshToken,
	                                 HttpServletResponse response){
		WebRefreshPresenter presenter = new WebRefreshPresenter(response, cookieFactory);
		refreshUseCase.execute(new RefreshRequest(refreshToken), presenter);
		return presenter.getResponseEntity();
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(@CookieValue(value = RefreshCookieFactory.COOKIE_NAME, required = false) String refreshToken,
	                                   @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization){
		logoutUseCase.execute(new LogoutRequest(refreshToken, JwtAuthenticationFilter.bearerToken(authorization)), () -> {
		});
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookieFactory.clear()).build();
	}
}
