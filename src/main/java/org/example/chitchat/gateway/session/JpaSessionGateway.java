package org.example.chitchat.gateway.session;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.domain.session.UserSession;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class JpaSessionGateway implements SessionGateway{
	private final UserSessionJpaRepository repository;

	@Override
	public UserSession save(UserSession session){
		UserSessionJpa entity = repository.findById(session.id()).orElseGet(() -> {
			UserSessionJpa created = new UserSessionJpa();
			created.setId(session.id());
			created.setCreatedAt(Instant.now());
			return created;
		});
		entity.setUserId(session.userId());
		entity.setExpirationTime(session.expirationTime());
		return construct(repository.save(entity));
	}

	@Override
	public Optional<UserSession> findById(String id){
		return repository.findById(id).map(JpaSessionGateway::construct);
	}

	@Override
	public void deleteById(String id){
		repository.deleteById(id);
	}

	private static UserSession construct(UserSessionJpa entity){
		return new UserSession(entity.getId(), entity.getUserId(), entity.getExpirationTime());
	}
}
