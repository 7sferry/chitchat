package org.example.chitchat.core.realtime.authenticate;

import org.example.chitchat.domain.session.AccessGrant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record AuthenticateSocketRequest(String currentUserId, AccessGrant presented){
}
