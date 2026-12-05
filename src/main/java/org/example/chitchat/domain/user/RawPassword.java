package org.example.chitchat.domain.user;

import org.example.chitchat.domain.common.exception.InvalidInputException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RawPassword(String value){
	public static final int MIN_LENGTH = 8;
	public static final int MAX_LENGTH = 100;

	public RawPassword{
		if(value == null || value.length() < MIN_LENGTH || value.length() > MAX_LENGTH){
			throw new InvalidInputException("Password must be " + MIN_LENGTH + "-" + MAX_LENGTH + " characters");
		}
	}

	@Override
	public String toString(){
		return "RawPassword[***]";
	}
}
