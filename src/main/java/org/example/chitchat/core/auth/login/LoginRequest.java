package org.example.chitchat.core.auth.login;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record LoginRequest(String username, String password){
	@Override
	public String toString(){
		return "LoginRequest[username=" + username + "]";
	}
}
