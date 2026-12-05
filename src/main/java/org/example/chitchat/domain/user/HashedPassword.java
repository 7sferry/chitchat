package org.example.chitchat.domain.user;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record HashedPassword(String value){
	@Override
	public String toString(){
		return "HashedPassword[***]";
	}
}
