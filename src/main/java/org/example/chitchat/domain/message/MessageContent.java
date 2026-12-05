package org.example.chitchat.domain.message;

import org.example.chitchat.domain.common.exception.InvalidInputException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record MessageContent(String value){
	public static final int MAX_LENGTH = 2000;

	public MessageContent{
		value = value == null ? "" : value.strip();
		if(value.isEmpty() || value.length() > MAX_LENGTH){
			throw new InvalidInputException("Message must be 1-" + MAX_LENGTH + " characters");
		}
	}
}
