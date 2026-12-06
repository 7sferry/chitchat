package org.example.chitchat.core.room;

import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.room.RoomMember;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface RoomNotifier{
	void announceJoined(String roomId, RoomMember member);

	void toModerators(String roomId, ChatEvent event);
}
