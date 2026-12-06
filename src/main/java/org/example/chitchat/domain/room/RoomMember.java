package org.example.chitchat.domain.room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomMember(String userId, String username, String displayName, Instant joinedAt, String lastReadMessageId,
                         MemberRole role){
	public RoomMember withRole(MemberRole newRole){
		return new RoomMember(userId, username, displayName, joinedAt, lastReadMessageId, newRole);
	}

	public boolean canModerate(){
		return role != null && role.canModerate();
	}
}
