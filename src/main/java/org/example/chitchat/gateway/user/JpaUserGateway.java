package org.example.chitchat.gateway.user;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.user.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class JpaUserGateway implements UserGateway{
	private final UserJpaRepository repository;

	@Override
	public boolean existsByUsername(String username){
		return repository.existsByUsername(username);
	}

	@Override
	public User save(User user){
		Instant now = Instant.now();
		UserJpa entity = repository.findById(user.id()).orElseGet(() -> {
			UserJpa created = new UserJpa();
			created.setId(user.id());
			created.setCreatedAt(now);
			return created;
		});
		entity.setUsername(user.username());
		entity.setDisplayName(user.displayName());
		entity.setPassword(user.password());
		entity.setUpdatedAt(now);
		try{
			return construct(repository.saveAndFlush(entity));
		} catch(DataIntegrityViolationException e){
			throw new ConflictException("Username is already taken");
		}
	}

	@Override
	public Optional<User> findByUsername(String username){
		return repository.findByUsername(username).map(JpaUserGateway::construct);
	}

	@Override
	public Optional<User> findById(String id){
		return repository.findById(id).map(JpaUserGateway::construct);
	}

	private static User construct(UserJpa entity){
		return new User(entity.getId(), entity.getUsername(), entity.getDisplayName(), entity.getPassword());
	}
}
