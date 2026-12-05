package org.example.chitchat.core.room;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class RoomMembershipTest{
	@Mock
	private RoomGateway roomGateway;
	@Mock
	private CacheHandler cacheHandler;
	@InjectMocks
	private RoomMembership membership;

	@Test
	void trustsACachedMembership(){
		given(cacheHandler.get(CacheKey.member("room-kopi", "01JIWAN"))).willReturn(Optional.of("1"));

		assertThat(membership.isMember("room-kopi", "01JIWAN")).isTrue();
		then(roomGateway).shouldHaveNoInteractions();
	}

	@Test
	void cachesAMembershipFoundInTheDatabase(){
		given(cacheHandler.get(CacheKey.member("room-teh", "01JNINA"))).willReturn(Optional.empty());
		given(roomGateway.isMember("room-teh", "01JNINA")).willReturn(true);

		assertThat(membership.isMember("room-teh", "01JNINA")).isTrue();
		then(cacheHandler).should().set(CacheKey.member("room-teh", "01JNINA"), "1",
				Duration.ofSeconds(CacheKey.MEMBER_CACHE_SECONDS));
	}

	@Test
	void neverCachesANonMember(){
		given(cacheHandler.get(CacheKey.member("room-susu", "01JEKO"))).willReturn(Optional.empty());
		given(roomGateway.isMember("room-susu", "01JEKO")).willReturn(false);

		assertThatThrownBy(() -> membership.requireMember("room-susu", "01JEKO")).isInstanceOf(NotFoundException.class);
		then(cacheHandler).should(never()).set(anyString(), anyString(), org.mockito.ArgumentMatchers.any(Duration.class));
	}

	@Test
	void treatsAMissingRoomIdAsNotAMember(){
		assertThat(membership.isMember(null, "01JEKO")).isFalse();
		then(cacheHandler).shouldHaveNoInteractions();
	}
}
