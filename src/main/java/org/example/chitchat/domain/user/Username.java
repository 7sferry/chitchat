package org.example.chitchat.domain.user;

import org.example.chitchat.domain.common.exception.InvalidInputException;

import java.util.Locale;
import java.util.regex.Pattern;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record Username(String value){
	private static final Pattern PATTERN = Pattern.compile("^[a-z0-9_.]{3,30}$");

	public Username{
		if(value == null){
			throw new InvalidInputException("Username is required");
		}
		value = normalize(value);
		if(!PATTERN.matcher(value).matches()){
			throw new InvalidInputException("Username must be 3-30 characters of letters, digits, '_' or '.'");
		}
	}

	public static String normalize(String value){
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}
}
