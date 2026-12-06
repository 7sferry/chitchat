package org.example.chitchat.core.auth.login;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.domain.session.UserSession;
import org.example.chitchat.domain.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultLoginUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private UserGateway userGateway;
	@Mock
	private SessionGateway sessionGateway;
	@Mock
	private SessionCache sessionCache;
	@Mock
	private PasswordTool passwordTool;
	@Mock
	private TokenProcessor tokenProcessor;
	@Mock
	private LoginPresenter presenter;
	@InjectMocks
	private DefaultLoginUseCase useCase;
	@Captor
	private ArgumentCaptor<UserSession> sessionCaptor;

	@Test
	void givenValidCredentials_whenLoggingIn_thenIssuesTokensAndStoresTheHashedSession(){
		User dewi = new User("01JDEWI", "dewi", "Dewi Lestari", "argon2-dewi");
		willReturn(Optional.of(dewi)).given(userGateway).findByUsername("dewi");
		willReturn(true).given(passwordTool).matches("kucing-oren", "argon2-dewi");
		willReturn("raw-refresh-dewi").given(tokenProcessor).generateRefreshToken();
		willReturn("hashed-refresh-dewi").given(tokenProcessor).hashToken("raw-refresh-dewi");
		willReturn(3600L).given(tokenProcessor).getRefreshDurationInSeconds();
		willAnswer(invocation -> invocation.getArgument(0)).given(sessionGateway).save(any(UserSession.class));
		willReturn("jwt-dewi").given(tokenProcessor).generateAccessToken(new AuthPrincipal("01JDEWI", "dewi", "Dewi Lestari"));

		useCase.execute(new LoginRequest(" Dewi ", "kucing-oren"), presenter);

		then(sessionGateway).should().save(sessionCaptor.capture());
		then(sessionCache).should().rememberAccessToken("hashed-refresh-dewi", "jwt-dewi");
		then(presenter).should().present(new LoginResponse("jwt-dewi", "raw-refresh-dewi"));
		softly.then(sessionCaptor.getValue().id()).isEqualTo("hashed-refresh-dewi");
		softly.then(sessionCaptor.getValue().userId()).isEqualTo("01JDEWI");
		softly.then(sessionCaptor.getValue().expirationTime()).isAfter(Instant.now().plusSeconds(3500));
	}

	@Test
	void givenAnUnknownUser_whenLoggingIn_thenSimulatesAHashAndRejects(){
		willReturn(Optional.empty()).given(userGateway).findByUsername("ghost");

		softly.thenThrownBy(() -> useCase.execute(new LoginRequest("ghost", "whatever1"), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(passwordTool).should().simulateMatch("whatever1");
		then(sessionGateway).should(never()).save(any(UserSession.class));
	}

	@Test
	void givenAWrongPassword_whenLoggingIn_thenRejects(){
		willReturn(Optional.of(new User("01JRINA", "rina", "Rina", "argon2-rina"))).given(userGateway).findByUsername("rina");
		willReturn(false).given(passwordTool).matches("salah", "argon2-rina");

		softly.thenThrownBy(() -> useCase.execute(new LoginRequest("rina", "salah"), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenABlankPassword_whenLoggingIn_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new LoginRequest("rina", " "), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(userGateway).shouldHaveNoInteractions();
	}
}
