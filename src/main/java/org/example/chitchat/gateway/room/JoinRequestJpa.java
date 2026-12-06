package org.example.chitchat.gateway.room;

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
@Table(name = "join_requests")
public class JoinRequestJpa{
	@Id
	@Column(length = 26)
	private String id;

	@Column(name = "room_id", nullable = false, length = 26)
	private String roomId;

	@Column(name = "user_id", nullable = false, length = 26)
	private String userId;

	@Column(name = "requested_at", nullable = false)
	private Instant requestedAt;
}
