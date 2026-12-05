package org.example.chitchat.core.auth.register;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RegisterRequest(String username, String displayName, String password){
	@Override
	public String toString(){
		return "RegisterRequest[username=" + username + "]";
	}
}
