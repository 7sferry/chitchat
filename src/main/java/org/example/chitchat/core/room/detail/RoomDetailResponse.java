package org.example.chitchat.core.room.detail;

import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.domain.room.RoomMember;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public record RoomDetailResponse(RoomView room, List<RoomMember> members){
}
