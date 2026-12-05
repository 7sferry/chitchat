package org.example.chitchat.core.auth.login;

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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultLoginUseCaseTest{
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
	@InjectMocks
	private DefaultLoginUseCase useCase;
	@Captor
	private ArgumentCaptor<UserSession> sessionCaptor;

	@Test
	void issuesTokensAndStoresTheHashedSession(){
		LoginPresenter presenter = mock(LoginPresenter.class);
		User dewi = new User("01JDEWI", "dewi", "Dewi Lestari", "argon2-dewi");
		given(userGateway.findByUsername("dewi")).willReturn(Optional.of(dewi));
		given(passwordTool.matches("kucing-oren", "argon2-dewi")).willReturn(true);
		given(tokenProcessor.generateRefreshToken()).willReturn("raw-refresh-dewi");
		given(tokenProcessor.hashToken("raw-refresh-dewi")).willReturn("hashed-refresh-dewi");
		given(tokenProcessor.getRefreshDurationInSeconds()).willReturn(3600L);
		given(sessionGateway.save(any(UserSession.class))).willAnswer(invocation -> invocation.getArgument(0));
		given(tokenProcessor.generateAccessToken(new AuthPrincipal("01JDEWI", "dewi", "Dewi Lestari")))
				.willReturn("jwt-dewi");

		useCase.execute(new LoginRequest(" Dewi ", "kucing-oren"), presenter);

		then(sessionGateway).should().save(sessionCaptor.capture());
		then(sessionCache).should().rememberAccessToken("hashed-refresh-dewi", "jwt-dewi");
		then(presenter).should().present(new LoginResponse("jwt-dewi", "raw-refresh-dewi"));
		thenSoftly(softly -> {
			softly.then(sessionCaptor.getValue().id()).isEqualTo("hashed-refresh-dewi");
			softly.then(sessionCaptor.getValue().userId()).isEqualTo("01JDEWI");
			softly.then(sessionCaptor.getValue().expirationTime()).isAfter(Instant.now().plusSeconds(3500));
		});
	}

	@Test
	void simulatesAHashForAnUnknownUser(){
		LoginPresenter presenter = mock(LoginPresenter.class);
		given(userGateway.findByUsername("ghost")).willReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.execute(new LoginRequest("ghost", "whatever1"), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(passwordTool).should().simulateMatch("whatever1");
		then(sessionGateway).should(never()).save(any(UserSession.class));
	}

	@Test
	void rejectsAWrongPassword(){
		LoginPresenter presenter = mock(LoginPresenter.class);
		given(userGateway.findByUsername("rina")).willReturn(Optional.of(new User("01JRINA", "rina", "Rina", "argon2-rina")));
		given(passwordTool.matches("salah", "argon2-rina")).willReturn(false);

		assertThatThrownBy(() -> useCase.execute(new LoginRequest("rina", "salah"), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void rejectsABlankPassword(){
		LoginPresenter presenter = mock(LoginPresenter.class);

		assertThatThrownBy(() -> useCase.execute(new LoginRequest("rina", " "), presenter))
				.isInstanceOf(UnauthorizedException.class);
		then(userGateway).shouldHaveNoInteractions();
	}
}
