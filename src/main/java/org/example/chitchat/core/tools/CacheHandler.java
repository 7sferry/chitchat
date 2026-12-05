package org.example.chitchat.core.tools;

import java.time.Duration;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface CacheHandler{
	Optional<String> get(String key);

	<T> Optional<T> get(String key, Class<T> type);

	void set(String key, Object value, Duration duration);

	boolean setIfAbsent(String key, String value, Duration duration);

	<T> Optional<T> getAndDelete(String key, Class<T> type);

	void delete(String key);
}
