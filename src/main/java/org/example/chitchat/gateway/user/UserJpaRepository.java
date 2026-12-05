package org.example.chitchat.gateway.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface UserJpaRepository extends JpaRepository<UserJpa, String>{
	boolean existsByUsername(String username);

	Optional<UserJpa> findByUsername(String username);
}
