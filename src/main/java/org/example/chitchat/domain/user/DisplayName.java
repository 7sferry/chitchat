package org.example.chitchat.domain.user;

import org.example.chitchat.domain.common.exception.InvalidInputException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record DisplayName(String value){
	public static final int MAX_LENGTH = 50;

	public DisplayName{
		value = value == null ? "" : value.strip();
		if(value.isEmpty() || value.length() > MAX_LENGTH){
			throw new InvalidInputException("Display name must be 1-" + MAX_LENGTH + " characters");
		}
	}
}
