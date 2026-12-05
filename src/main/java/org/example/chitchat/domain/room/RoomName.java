package org.example.chitchat.domain.room;

import org.example.chitchat.domain.common.exception.InvalidInputException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomName(String value){
	public static final int MAX_LENGTH = 60;

	public RoomName{
		value = value == null ? "" : value.strip();
		if(value.isEmpty() || value.length() > MAX_LENGTH){
			throw new InvalidInputException("Room name must be 1-" + MAX_LENGTH + " characters");
		}
	}
}
