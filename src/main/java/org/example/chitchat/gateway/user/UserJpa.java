package org.example.chitchat.gateway.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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
@Table(name = "users")
public class UserJpa{
	@Id
	@Column(length = 26)
	private String id;
	@Column(nullable = false, length = 30)
	private String username;
	@Column(name = "display_name", nullable = false, length = 50)
	private String displayName;
	@Column(nullable = false)
	private String password;
	@Version
	private Integer version;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
