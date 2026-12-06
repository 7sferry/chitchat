package org.example.chitchat.core.session;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.domain.session.UserSession;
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
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultSessionCacheTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private SessionGateway gateway;
	@Mock
	private CacheHandler cacheHandler;
	@Mock
	private TokenProcessor tokenProcessor;
	@Captor
	private ArgumentCaptor<Duration> durationCaptor;
	@InjectMocks
	private DefaultSessionCache sessionCache;

	@Test
	void givenALongLivedSession_whenRemembered_thenItIsCachedForAtMostThreeHours(){
		UserSession session = new UserSession("hash-rina", "01JRINA", Instant.now().plus(Duration.ofDays(20)));

		sessionCache.remember(session);

		then(cacheHandler).should().set(eq(CacheKey.SESSION + "hash-rina"), eq(session), durationCaptor.capture());
		softly.then(durationCaptor.getValue()).isEqualTo(Duration.ofSeconds(CacheKey.SESSION_CACHE_MAX_SECONDS));
	}

	@Test
	void givenAnExpiredSession_whenRemembered_thenNothingIsCached(){
		sessionCache.remember(new UserSession("hash-lama", "01JLAMA", Instant.now().minusSeconds(1)));

		then(cacheHandler).shouldHaveNoInteractions();
	}

	@Test
	void givenACachedSession_whenFound_thenTheDatabaseIsNotRead(){
		UserSession session = new UserSession("hash-rina", "01JRINA", Instant.now().plus(Duration.ofDays(1)));
		willReturn(Optional.of(session)).given(cacheHandler).get(CacheKey.SESSION + "hash-rina", UserSession.class);

		softly.then(sessionCache.find("hash-rina")).contains(session);
		then(gateway).shouldHaveNoInteractions();
	}

	@Test
	void givenASessionOnlyInTheDatabase_whenFound_thenItIsCached(){
		UserSession session = new UserSession("hash-budi", "01JBUDI", Instant.now().plus(Duration.ofDays(1)));
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.SESSION + "hash-budi", UserSession.class);
		willReturn(Optional.of(session)).given(gateway).findById("hash-budi");

		softly.then(sessionCache.find("hash-budi")).contains(session);
		then(cacheHandler).should().set(eq(CacheKey.SESSION + "hash-budi"), eq(session), any(Duration.class));
	}

	@Test
	void givenASession_whenForgotten_thenItsSessionAndAccessTokenKeysAreDeleted(){
		sessionCache.forget("hash-rina");

		then(cacheHandler).should().delete(CacheKey.SESSION + "hash-rina");
		then(cacheHandler).should().delete(CacheKey.ACCESS + "hash-rina");
	}

	@Test
	void givenAnAccessToken_whenRemembered_thenItExpiresBeforeTheTokenItself(){
		willReturn(900L).given(tokenProcessor).getAccessDurationInSeconds();

		sessionCache.rememberAccessToken("hash-rina", "jwt-rina");

		then(cacheHandler).should().set(CacheKey.ACCESS + "hash-rina", "jwt-rina",
				Duration.ofSeconds(900 - CacheKey.ACCESS_CACHE_EARLY_EXPIRY_SECONDS));
	}

	@Test
	void givenAnAccessLifetimeNoLongerThanTheEarlyExpiry_whenRemembered_thenNothingIsCached(){
		willReturn(CacheKey.ACCESS_CACHE_EARLY_EXPIRY_SECONDS).given(tokenProcessor).getAccessDurationInSeconds();

		sessionCache.rememberAccessToken("hash-rina", "jwt-rina");

		then(cacheHandler).should(never()).set(anyString(), any(), any(Duration.class));
	}

	@Test
	void givenACachedAccessToken_whenFound_thenReturnsIt(){
		willReturn(Optional.of("jwt-rina")).given(cacheHandler).get(CacheKey.ACCESS + "hash-rina");

		softly.then(sessionCache.findAccessToken("hash-rina")).contains("jwt-rina");
	}
}
