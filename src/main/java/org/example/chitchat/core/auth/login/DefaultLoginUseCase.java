package org.example.chitchat.core.auth.login;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.domain.session.UserSession;
import org.example.chitchat.domain.user.User;
import org.example.chitchat.domain.user.Username;

import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultLoginUseCase implements LoginUseCase{
	private static final String FAILED_MESSAGE = "Incorrect username or password";

	private final UserGateway userGateway;
	private final SessionGateway sessionGateway;
	private final SessionCache sessionCache;
	private final PasswordTool passwordTool;
	private final TokenProcessor tokenProcessor;

	@Override
	public void execute(LoginRequest request, LoginPresenter presenter){
		if(request == null || isBlank(request.username()) || isBlank(request.password())){
			throw new UnauthorizedException(FAILED_MESSAGE);
		}
		Optional<User> found = userGateway.findByUsername(Username.normalize(request.username()));
		if(found.isEmpty()){
			passwordTool.simulateMatch(request.password());
			throw new UnauthorizedException(FAILED_MESSAGE);
		}
		User user = found.get();
		if(!passwordTool.matches(request.password(), user.password())){
			throw new UnauthorizedException(FAILED_MESSAGE);
		}
		String refreshToken = tokenProcessor.generateRefreshToken();
		String hashedRefreshToken = tokenProcessor.hashToken(refreshToken);
		Instant expirationTime = Instant.now().plusSeconds(tokenProcessor.getRefreshDurationInSeconds());
		UserSession session = sessionGateway.save(UserSession.create(hashedRefreshToken, user.id(), expirationTime));
		sessionCache.remember(session);
		String accessToken = tokenProcessor.generateAccessToken(AuthPrincipal.of(user));
		sessionCache.rememberAccessToken(hashedRefreshToken, accessToken);
		presenter.present(new LoginResponse(accessToken, refreshToken));
	}

	private static boolean isBlank(String value){
		return value == null || value.isBlank();
	}
}
