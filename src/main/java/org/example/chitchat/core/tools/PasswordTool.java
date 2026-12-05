package org.example.chitchat.core.tools;

import org.example.chitchat.domain.user.HashedPassword;
import org.example.chitchat.domain.user.RawPassword;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface PasswordTool{
	HashedPassword hash(RawPassword rawPassword);

	boolean matches(String rawPassword, String hashedPassword);

	void simulateMatch(String rawPassword);
}
