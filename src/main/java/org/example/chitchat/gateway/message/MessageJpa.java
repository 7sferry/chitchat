package org.example.chitchat.gateway.message;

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
import org.example.chitchat.domain.message.MessageKind;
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
@Table(name = "messages")
public class MessageJpa implements Persistable<String>{
	@Id
	@Column(length = 26)
	private String id;
	@Column(name = "room_id", nullable = false, length = 26)
	private String roomId;
	@Column(name = "sender_id", nullable = false, length = 26)
	private String senderId;
	@Column(nullable = false, length = 2000)
	private String content;
	@Column(name = "client_id", nullable = false, length = 64)
	private String clientId;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private MessageKind kind;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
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
