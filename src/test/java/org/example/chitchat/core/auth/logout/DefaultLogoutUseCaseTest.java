package org.example.chitchat.core.auth.logout;

import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.AccessTokenReader;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultLogoutUseCaseTest{
	private static final AuthPrincipal MAYA = new AuthPrincipal("01JMAYA", "maya", "Maya");

	@Mock
	private SessionGateway sessionGateway;
	@Mock
	private SessionCache sessionCache;
	@Mock
	private TokenProcessor tokenProcessor;
	@Mock
	private AccessTokenReader accessTokenReader;
	@Mock
	private TokenRevocation tokenRevocation;
	@InjectMocks
	private DefaultLogoutUseCase useCase;

	@Test
	void deletesTheSessionAndRevokesItsCachedAccessToken(){
		LogoutPresenter presenter = mock(LogoutPresenter.class);
		given(tokenProcessor.hashToken("raw-maya")).willReturn("hash-maya");
		given(sessionCache.findAccessToken("hash-maya")).willReturn(Optional.of("jwt-maya"));
		given(accessTokenReader.read("jwt-maya"))
				.willReturn(Optional.of(new AccessGrant(MAYA, "jti-maya", Instant.now().plusSeconds(600))));

		useCase.execute(new LogoutRequest("raw-maya", null), presenter);

		then(sessionGateway).should().deleteById("hash-maya");
		then(sessionCache).should().forget("hash-maya");
		then(tokenRevocation).should().revoke(eq("jti-maya"), any(Duration.class));
		then(presenter).should().present();
	}

	@Test
	void alsoRevokesTheBearerTokenOfTheTabThatLogsOut(){
		LogoutPresenter presenter = mock(LogoutPresenter.class);
		given(tokenProcessor.hashToken("raw-maya")).willReturn("hash-maya");
		given(sessionCache.findAccessToken("hash-maya")).willReturn(Optional.of("jwt-maya-new"));
		given(accessTokenReader.read("jwt-maya-new"))
				.willReturn(Optional.of(new AccessGrant(MAYA, "jti-maya-new", Instant.now().plusSeconds(890))));
		given(accessTokenReader.read("jwt-maya-old"))
				.willReturn(Optional.of(new AccessGrant(MAYA, "jti-maya-old", Instant.now().plusSeconds(400))));

		useCase.execute(new LogoutRequest("raw-maya", "jwt-maya-old"), presenter);

		then(tokenRevocation).should().revoke(eq("jti-maya-new"), any(Duration.class));
		then(tokenRevocation).should().revoke(eq("jti-maya-old"), any(Duration.class));
	}

	@Test
	void revokesOnlyForTheTokensRemainingLifetime(){
		given(accessTokenReader.read("jwt-maya"))
				.willReturn(Optional.of(new AccessGrant(MAYA, "jti-maya", Instant.now().plusSeconds(300))));

		useCase.execute(new LogoutRequest(null, "jwt-maya"), mock(LogoutPresenter.class));

		then(tokenRevocation).should().revoke(eq("jti-maya"), argThat(remaining ->
				remaining.compareTo(Duration.ofSeconds(295)) > 0 && remaining.compareTo(Duration.ofSeconds(300)) <= 0));
		then(sessionGateway).shouldHaveNoInteractions();
	}

	@Test
	void skipsInvalidExpiredOrUnidentifiedTokens(){
		given(accessTokenReader.read("garbage")).willReturn(Optional.empty());
		useCase.execute(new LogoutRequest(null, "garbage"), mock(LogoutPresenter.class));
		given(accessTokenReader.read("jwt-old")).willReturn(Optional.of(new AccessGrant(MAYA, "jti-old", Instant.now().minusSeconds(1))));
		useCase.execute(new LogoutRequest(null, "jwt-old"), mock(LogoutPresenter.class));
		given(accessTokenReader.read("jwt-legacy")).willReturn(Optional.of(new AccessGrant(MAYA, null, Instant.now().plusSeconds(60))));
		useCase.execute(new LogoutRequest(null, "jwt-legacy"), mock(LogoutPresenter.class));

		then(tokenRevocation).should(never()).revoke(anyString(), any());
	}

	@Test
	void stillPresentsWithoutAnyToken(){
		LogoutPresenter presenter = mock(LogoutPresenter.class);

		useCase.execute(new LogoutRequest(null, null), presenter);

		then(sessionGateway).shouldHaveNoInteractions();
		then(tokenRevocation).shouldHaveNoInteractions();
		then(presenter).should().present();
	}
}
