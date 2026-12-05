package org.example.chitchat.domain.user;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record User(String id, String username, String displayName, String password){

	public static User register(String id, Username username, DisplayName displayName, HashedPassword password){
		return new User(id, username.value(), displayName.value(), password.value());
	}

	@Override
	public String toString(){
		return "User[id=" + id + ", username=" + username + "]";
	}
}
