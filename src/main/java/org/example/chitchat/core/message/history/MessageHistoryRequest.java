package org.example.chitchat.core.message.history;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record MessageHistoryRequest(String userId, String roomId, String before, Integer limit){
}
