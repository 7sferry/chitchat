package org.example.chitchat.gateway.cache;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.tools.CacheHandler;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class RedisCacheHandler implements CacheHandler{
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	@Override
	public Optional<String> get(String key){
		return Optional.ofNullable(redisTemplate.opsForValue().get(key));
	}

	@Override
	public <T> Optional<T> get(String key, Class<T> type){
		return get(key).map(value -> objectMapper.readValue(value, type));
	}

	@Override
	public void set(String key, Object value, Duration duration){
		redisTemplate.opsForValue().set(key, serialize(value), duration);
	}

	@Override
	public boolean setIfAbsent(String key, String value, Duration duration){
		return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, duration));
	}

	@Override
	public <T> Optional<T> getAndDelete(String key, Class<T> type){
		return Optional.ofNullable(redisTemplate.opsForValue().getAndDelete(key))
				.map(value -> objectMapper.readValue(value, type));
	}

	@Override
	public void delete(String key){
		redisTemplate.delete(key);
	}

	private String serialize(Object value){
		return value instanceof String text ? text : objectMapper.writeValueAsString(value);
	}
}
