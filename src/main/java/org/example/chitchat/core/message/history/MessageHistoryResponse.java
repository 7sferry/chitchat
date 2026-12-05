package org.example.chitchat.core.message.history;

import org.example.chitchat.domain.message.ChatMessage;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record MessageHistoryResponse(List<ChatMessage> messages, boolean hasMore){
}
