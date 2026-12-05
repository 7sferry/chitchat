package org.example.chitchat.domain.message;

import org.example.chitchat.domain.common.exception.InvalidInputException;

import java.util.regex.Pattern;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record ClientMessageId(String value){
	public static final int MAX_LENGTH = 64;
	private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1," + MAX_LENGTH + "}$");

	public ClientMessageId{
		if(value == null || !PATTERN.matcher(value).matches()){
			throw new InvalidInputException("Client message id must be 1-" + MAX_LENGTH + " letters, digits, '-' or '_'");
		}
	}
}
