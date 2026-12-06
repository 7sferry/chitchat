package org.example.chitchat.gateway.room;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.example.chitchat.domain.room.MemberRole;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Getter
@Setter
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "room_members")
public class RoomMemberJpa implements Persistable<String>{
	@Id
	@Column(length = 26)
	private String id;
	@Column(name = "room_id", nullable = false, length = 26)
	private String roomId;
	@Column(name = "user_id", nullable = false, length = 26)
	private String userId;
	@Column(name = "joined_at", nullable = false)
	private Instant joinedAt;
	@Column(name = "last_read_message_id", length = 26)
	private String lastReadMessageId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 12)
	private MemberRole role;
	@Transient
	private boolean fresh = true;

	@Override
	public boolean isNew(){
		return fresh;
	}

	@PostPersist
	@PostLoad
	void markPersisted(){
		fresh = false;
	}
}
