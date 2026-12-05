package org.example.chitchat.gateway.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Getter
@Setter
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "user_sessions")
public class UserSessionJpa{
	@Id
	@Column(length = 100)
	private String id;
	@Column(name = "user_id", nullable = false, length = 26)
	private String userId;
	@Column(name = "expiration_time", nullable = false)
	private Instant expirationTime;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
}
