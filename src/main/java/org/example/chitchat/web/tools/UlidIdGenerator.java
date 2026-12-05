package org.example.chitchat.web.tools;

import de.huxhorn.sulky.ulid.ULID;
import org.example.chitchat.core.tools.IdGenerator;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public class UlidIdGenerator implements IdGenerator{
	private static final ULID ULID = new ULID();

	@Override
	public String generateId(){
		return ULID.nextULID();
	}
}
