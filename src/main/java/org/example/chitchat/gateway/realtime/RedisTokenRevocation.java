package org.example.chitchat.gateway.realtime;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.TokenRevocation;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class RedisTokenRevocation implements TokenRevocation{
	private final StringRedisTemplate redisTemplate;

	@Override
	public void revoke(String tokenId, Duration remaining){
		if(tokenId == null || remaining == null || remaining.isNegative() || remaining.isZero()){
			return;
		}
		redisTemplate.opsForValue().set(CacheKey.REVOKED_TOKEN + tokenId, "1", remaining);
		redisTemplate.convertAndSend(RevokedTokenChannel.NAME, tokenId);
	}

	@Override
	public boolean isRevoked(String tokenId){
		return tokenId != null && Boolean.TRUE.equals(redisTemplate.hasKey(CacheKey.REVOKED_TOKEN + tokenId));
	}

	@Override
	public Set<String> revokedAmong(Collection<String> tokenIds){
		if(tokenIds == null || tokenIds.isEmpty()){
			return Set.of();
		}
		List<String> ids = List.copyOf(tokenIds);
		List<String> values = redisTemplate.opsForValue().multiGet(ids.stream().map(id -> CacheKey.REVOKED_TOKEN + id).toList());
		Set<String> revoked = new HashSet<>();
		for(int i = 0; values != null && i < ids.size(); i++){
			if(values.get(i) != null){
				revoked.add(ids.get(i));
			}
		}
		return revoked;
	}
}
