package org.example.chitchat.core.auth.refresh;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.user.UserGateway;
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

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultRefreshUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private UserGateway userGateway;
	@Mock
	private SessionGateway sessionGateway;
	@Mock
	private SessionCache sessionCache;
	@Mock
	private CacheHandler cacheHandler;
	@Mock
	private TokenProcessor tokenProcessor;
	@Mock
	private RefreshPresenter presenter;
	@InjectMocks
	private DefaultRefreshUseCase useCase;
	@Captor
	private ArgumentCaptor<UserSession> sessionCaptor;

	@Test
	void givenNoCookie_whenRefreshing_thenRejects(){
		useCase.execute(new RefreshRequest(null), presenter);

		then(presenter).should().presentUnauthorized();
		then(tokenProcessor).shouldHaveNoInteractions();
	}

	@Test
	void givenAnUnknownSession_whenRefreshing_thenRejects(){
		willReturn("hash-joko").given(tokenProcessor).hashToken("raw-joko");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-joko", RefreshResponse.class);
		willReturn(Optional.empty()).given(sessionCache).find("hash-joko");

		useCase.execute(new RefreshRequest("raw-joko"), presenter);

		then(presenter).should().presentUnauthorized();
	}

	@Test
	void givenAnExpiredSession_whenRefreshing_thenRejects(){
		willReturn("hash-sari").given(tokenProcessor).hashToken("raw-sari");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-sari", RefreshResponse.class);
		willReturn(Optional.of(new UserSession("hash-sari", "01JSARI", Instant.now().minusSeconds(5))))
				.given(sessionCache).find("hash-sari");

		useCase.execute(new RefreshRequest("raw-sari"), presenter);

		then(presenter).should().presentUnauthorized();
		then(userGateway).shouldHaveNoInteractions();
	}

	@Test
	void givenRotationIsNotDue_whenRefreshing_thenReturnsTheCachedAccessToken(){
		willReturn("hash-tono").given(tokenProcessor).hashToken("raw-tono");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-tono", RefreshResponse.class);
		willReturn(Optional.of(new UserSession("hash-tono", "01JTONO", Instant.now().plus(Duration.ofDays(20)))))
				.given(sessionCache).find("hash-tono");
		willReturn(Optional.of(new User("01JTONO", "tono", "Tono", "argon2-tono"))).given(userGateway).findById("01JTONO");
		willReturn(Duration.ofDays(7).toSeconds()).given(tokenProcessor).getRotationDurationBeforeExpireInSeconds();
		willReturn(Optional.of("cached-jwt-tono")).given(sessionCache).findAccessToken("hash-tono");

		useCase.execute(new RefreshRequest("raw-tono"), presenter);

		then(presenter).should().presentToken(new RefreshResponse("cached-jwt-tono", null));
		then(sessionGateway).shouldHaveNoInteractions();
		then(tokenProcessor).should(never()).generateAccessToken(any(AuthPrincipal.class));
	}

	@Test
	void givenNoCachedAccessToken_whenRefreshing_thenMintsAndCachesOne(){
		willReturn("hash-wati").given(tokenProcessor).hashToken("raw-wati");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-wati", RefreshResponse.class);
		willReturn(Optional.of(new UserSession("hash-wati", "01JWATI", Instant.now().plus(Duration.ofDays(25)))))
				.given(sessionCache).find("hash-wati");
		willReturn(Optional.of(new User("01JWATI", "wati", "Wati", "argon2-wati"))).given(userGateway).findById("01JWATI");
		willReturn(Duration.ofDays(7).toSeconds()).given(tokenProcessor).getRotationDurationBeforeExpireInSeconds();
		willReturn(Optional.empty()).given(sessionCache).findAccessToken("hash-wati");
		willReturn("fresh-jwt-wati").given(tokenProcessor).generateAccessToken(new AuthPrincipal("01JWATI", "wati", "Wati"));

		useCase.execute(new RefreshRequest("raw-wati"), presenter);

		then(sessionCache).should().rememberAccessToken("hash-wati", "fresh-jwt-wati");
		then(presenter).should().presentToken(new RefreshResponse("fresh-jwt-wati", null));
	}

	@Test
	void givenASessionNearExpiry_whenRefreshing_thenRotatesAndGracesTheOldSession(){
		willReturn("hash-agus").given(tokenProcessor).hashToken("raw-agus");
		willReturn("hash-agus-2").given(tokenProcessor).hashToken("raw-agus-2");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-agus", RefreshResponse.class);
		UserSession current = new UserSession("hash-agus", "01JAGUS", Instant.now().plus(Duration.ofDays(2)));
		willReturn(Optional.of(current)).given(sessionCache).find("hash-agus");
		willReturn(Optional.of(new User("01JAGUS", "agus", "Agus", "argon2-agus"))).given(userGateway).findById("01JAGUS");
		willReturn(Duration.ofDays(7).toSeconds()).given(tokenProcessor).getRotationDurationBeforeExpireInSeconds();
		willReturn(Duration.ofDays(30).toSeconds()).given(tokenProcessor).getRefreshDurationInSeconds();
		willReturn(true).given(cacheHandler).setIfAbsent(eq(CacheKey.ROTATING + "hash-agus"), anyString(), any(Duration.class));
		willAnswer(invocation -> invocation.getArgument(0)).given(sessionGateway).save(any(UserSession.class));
		willReturn("raw-agus-2").given(tokenProcessor).generateRefreshToken();
		willReturn("jwt-agus").given(tokenProcessor).generateAccessToken(new AuthPrincipal("01JAGUS", "agus", "Agus"));

		useCase.execute(new RefreshRequest("raw-agus"), presenter);

		then(sessionGateway).should(times(2)).save(sessionCaptor.capture());
		then(presenter).should().presentRotatedToken(new RefreshResponse("jwt-agus", "raw-agus-2"));
		then(cacheHandler).should().set(eq(CacheKey.ROTATED + "hash-agus"), eq(new RefreshResponse("jwt-agus", "raw-agus-2")),
				any(Duration.class));
		then(sessionCache).should().forget("hash-agus");
		UserSession graced = sessionCaptor.getAllValues().get(0);
		UserSession fresh = sessionCaptor.getAllValues().get(1);
		softly.then(graced.id()).isEqualTo("hash-agus");
		softly.then(graced.expirationTime()).isBefore(Instant.now().plusSeconds(CacheKey.ROTATION_GRACE_SECONDS + 1));
		softly.then(fresh.id()).isEqualTo("hash-agus-2");
		softly.then(fresh.expirationTime()).isAfter(Instant.now().plus(Duration.ofDays(29)));
	}

	@Test
	void givenAnotherNodeIsRotating_whenRefreshing_thenFallsBackToTheCachedAccessToken(){
		willReturn("hash-lina").given(tokenProcessor).hashToken("raw-lina");
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.ROTATED + "hash-lina", RefreshResponse.class);
		willReturn(Optional.of(new UserSession("hash-lina", "01JLINA", Instant.now().plus(Duration.ofDays(1)))))
				.given(sessionCache).find("hash-lina");
		willReturn(Optional.of(new User("01JLINA", "lina", "Lina", "argon2-lina"))).given(userGateway).findById("01JLINA");
		willReturn(Duration.ofDays(7).toSeconds()).given(tokenProcessor).getRotationDurationBeforeExpireInSeconds();
		willReturn(false).given(cacheHandler).setIfAbsent(eq(CacheKey.ROTATING + "hash-lina"), anyString(), any(Duration.class));
		willReturn(Optional.of("cached-jwt-lina")).given(sessionCache).findAccessToken("hash-lina");

		useCase.execute(new RefreshRequest("raw-lina"), presenter);

		then(presenter).should().presentToken(new RefreshResponse("cached-jwt-lina", null));
		then(sessionGateway).shouldHaveNoInteractions();
	}

	@Test
	void givenARecentRotation_whenAConcurrentCallerRefreshes_thenReplaysIt(){
		willReturn("hash-yudi").given(tokenProcessor).hashToken("raw-yudi");
		willReturn(Optional.of(new RefreshResponse("jwt-yudi", "raw-yudi-2")))
				.given(cacheHandler).get(CacheKey.ROTATED + "hash-yudi", RefreshResponse.class);

		useCase.execute(new RefreshRequest("raw-yudi"), presenter);

		then(presenter).should().presentRotatedToken(new RefreshResponse("jwt-yudi", "raw-yudi-2"));
		then(sessionCache).shouldHaveNoInteractions();
	}
}
