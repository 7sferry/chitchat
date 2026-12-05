package org.example.chitchat.core.auth.refresh;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RefreshRequest(String refreshToken){
	@Override
	public String toString(){
		return "RefreshRequest[***]";
	}
}
