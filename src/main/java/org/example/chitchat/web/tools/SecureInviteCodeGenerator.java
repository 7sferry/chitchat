package org.example.chitchat.web.tools;

import org.example.chitchat.core.tools.InviteCodeGenerator;
import org.example.chitchat.domain.room.InviteCode;

import java.security.SecureRandom;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public class SecureInviteCodeGenerator implements InviteCodeGenerator{
	private static final SecureRandom random = new SecureRandom();

	@Override
	public String generate(){
		StringBuilder builder = new StringBuilder(InviteCode.LENGTH);
		for(int i = 0; i < InviteCode.LENGTH; i++){
			builder.append(InviteCode.ALPHABET.charAt(random.nextInt(InviteCode.ALPHABET.length())));
		}
		return builder.toString();
	}
}
