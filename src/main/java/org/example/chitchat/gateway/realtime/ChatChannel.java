package org.example.chitchat.gateway.realtime;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public final class ChatChannel{
	public static final String PREFIX = "chitchat:chat:room:";
	public static final String PATTERN = PREFIX + "*";

	private ChatChannel(){
	}

	public static String of(String roomId){
		return PREFIX + roomId;
	}
}
