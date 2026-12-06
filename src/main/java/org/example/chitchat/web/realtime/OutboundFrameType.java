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
	TYPING,
	READ,
	ERROR,
	PONG
}
