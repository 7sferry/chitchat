package org.example.chitchat.domain.room;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public enum MemberRole{
	SUPER_ADMIN,
	ADMIN,
	MEMBER;

	public boolean canModerate(){
		return this == SUPER_ADMIN || this == ADMIN;
	}
}
