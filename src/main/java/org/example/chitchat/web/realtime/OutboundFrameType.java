package org.example.chitchat.web.realtime;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public enum OutboundFrameType{
	WELCOME,
	AUTHED,
	SUBSCRIBED,
	UNSUBSCRIBED,
	ACK,
	MESSAGE,
	MEMBER_JOINED,
	MEMBER_LEFT,
	MEMBER_ROLE_CHANGED,
	TYPING,
	READ,
	ROOM_UPDATED,
	ROOM_DELETED,
	JOIN_REQUESTED,
	JOIN_REQUEST_CLOSED,
	JOIN_APPROVED,
	JOIN_REJECTED,
	ERROR,
	PONG
}
