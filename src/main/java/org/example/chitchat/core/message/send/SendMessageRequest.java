package org.example.chitchat.core.message.send;

import org.example.chitchat.domain.session.AuthPrincipal;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record SendMessageRequest(AuthPrincipal sender, String roomId, String content, String clientId){
}
