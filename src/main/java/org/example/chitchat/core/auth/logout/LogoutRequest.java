package org.example.chitchat.core.auth.logout;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record LogoutRequest(String refreshToken, String accessToken){
	@Override
	public String toString(){
		return "LogoutRequest[***]";
	}
}
