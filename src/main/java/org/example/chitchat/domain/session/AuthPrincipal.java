package org.example.chitchat.domain.session;

import org.example.chitchat.domain.user.User;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record AuthPrincipal(String userId, String username, String displayName){

	public static AuthPrincipal of(User user){
		return new AuthPrincipal(user.id(), user.username(), user.displayName());
	}
}
