package org.example.chitchat.gateway.room;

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
@Table(name = "rooms")
public class RoomJpa{
	@Id
	@Column(length = 26)
	private String id;
	@Column(nullable = false, length = 60)
	private String name;
	@Column(name = "owner_id", nullable = false, length = 26)
	private String ownerId;
	@Column(name = "invite_code", nullable = false, length = 16)
	private String inviteCode;

	@Column(name = "join_approval", nullable = false)
	private boolean joinApproval;

	@Column(name = "deleted_at")
	private Instant deletedAt;
	@Version
	private Integer version;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
