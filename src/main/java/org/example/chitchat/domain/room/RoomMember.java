package org.example.chitchat.domain.room;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomMember(String userId, String username, String displayName, Instant joinedAt, String lastReadMessageId){
}
