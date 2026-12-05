package org.example.chitchat.domain.room;

import org.example.chitchat.domain.common.exception.InvalidInputException;

import java.util.Locale;
import java.util.regex.Pattern;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record InviteCode(String value){
	public static final String ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
	public static final int LENGTH = 10;
	private static final Pattern PATTERN = Pattern.compile("^[" + ALPHABET + "]{" + LENGTH + "}$");

	public InviteCode{
		value = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
		if(!PATTERN.matcher(value).matches()){
			throw new InvalidInputException("Invite code is malformed");
		}
	}
}
