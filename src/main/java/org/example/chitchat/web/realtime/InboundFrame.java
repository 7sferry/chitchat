package org.example.chitchat.web.realtime;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record InboundFrame(InboundFrameType type, String roomId, String content, String clientId, String messageId,
                           String accessToken){
}
