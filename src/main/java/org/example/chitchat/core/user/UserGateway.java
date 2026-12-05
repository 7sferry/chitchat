package org.example.chitchat.core.user;

import org.example.chitchat.domain.user.User;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface UserGateway{
	boolean existsByUsername(String username);

	User save(User user);

	Optional<User> findByUsername(String username);

	Optional<User> findById(String id);
}
