/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

export interface ChatMessage {
	id: string;
	roomId: string;
	senderId: string;
	senderUsername: string;
	senderDisplayName: string;
	content: string;
	createdAt: string;
}

export interface RoomMember {
	userId: string;
	username: string;
	displayName: string;
	joinedAt: string;
}

export type ServerFrame =
		| {type: 'WELCOME'; nodeId: string; userId: string}
		| {type: 'SUBSCRIBED'; roomId: string}
		| {type: 'UNSUBSCRIBED'; roomId: string}
		| {type: 'ACK'; roomId: string; clientId: string; message: ChatMessage}
		| {type: 'MESSAGE'; roomId: string; message: ChatMessage; userId: string}
		| {type: 'MEMBER_JOINED'; roomId: string; member: RoomMember; userId: string}
		| {type: 'MEMBER_LEFT'; roomId: string; userId: string}
		| {type: 'ERROR'; roomId?: string; clientId?: string; code: string; error: string}
		| {type: 'PONG'};

export type ClientFrame =
		| {type: 'SUBSCRIBE'; roomId: string}
		| {type: 'UNSUBSCRIBE'; roomId: string}
		| {type: 'SEND'; roomId: string; content: string; clientId: string}
		| {type: 'PING'};
