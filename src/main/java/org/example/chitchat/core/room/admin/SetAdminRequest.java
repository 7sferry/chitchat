package org.example.chitchat.core.room.admin;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record SetAdminRequest(String userId, String roomId, String targetUserId, boolean admin){
}
