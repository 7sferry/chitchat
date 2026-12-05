package org.example.chitchat.domain.message;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ChatMessage(String id, String roomId, String senderId, String senderUsername, String senderDisplayName,
                          String content, Instant createdAt){
}
