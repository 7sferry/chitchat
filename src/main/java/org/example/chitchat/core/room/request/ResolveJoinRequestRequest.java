package org.example.chitchat.core.room.request;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ResolveJoinRequestRequest(String userId, String roomId, String requestId, boolean approve){
}
