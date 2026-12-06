package org.example.chitchat.core.room;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultRoomMembershipTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private CacheHandler cacheHandler;
	@InjectMocks
	private DefaultRoomMembership membership;

	@Test
	void givenACachedMembership_whenChecking_thenTrustsItWithoutTheDatabase(){
		willReturn(Optional.of("1")).given(cacheHandler).get(CacheKey.member("room-kopi", "01JIWAN"));

		softly.then(membership.isMember("room-kopi", "01JIWAN")).isTrue();
		then(roomGateway).shouldHaveNoInteractions();
	}

	@Test
	void givenAMembershipOnlyInTheDatabase_whenChecking_thenCachesIt(){
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.member("room-teh", "01JNINA"));
		willReturn(true).given(roomGateway).isMember("room-teh", "01JNINA");

		softly.then(membership.isMember("room-teh", "01JNINA")).isTrue();
		then(cacheHandler).should().set(CacheKey.member("room-teh", "01JNINA"), "1",
				Duration.ofSeconds(CacheKey.MEMBER_CACHE_SECONDS));
	}

	@Test
	void givenANonMember_whenChecking_thenNeverCachesIt(){
		willReturn(Optional.empty()).given(cacheHandler).get(CacheKey.member("room-susu", "01JEKO"));
		willReturn(false).given(roomGateway).isMember("room-susu", "01JEKO");

		softly.thenThrownBy(() -> membership.requireMember("room-susu", "01JEKO")).isInstanceOf(NotFoundException.class);
		then(cacheHandler).should(never()).set(anyString(), anyString(), any(Duration.class));
	}

	@Test
	void givenNoRoomId_whenChecking_thenIsNotAMember(){
		softly.then(membership.isMember(null, "01JEKO")).isFalse();
		then(cacheHandler).shouldHaveNoInteractions();
	}

	@Test
	void givenACachedMembership_whenForgotten_thenItsCacheKeyIsDeleted(){
		membership.forget("room-kopi", "01JIWAN");

		then(cacheHandler).should().delete(CacheKey.member("room-kopi", "01JIWAN"));
	}
}
