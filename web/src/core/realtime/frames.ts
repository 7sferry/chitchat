/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

export type MessageKind = 'TEXT' | 'JOINED' | 'LEFT';

export type MemberRole = 'SUPER_ADMIN' | 'ADMIN' | 'MEMBER';

export interface ChatMessage {
	id: string;
	roomId: string;
	senderId: string;
	senderUsername: string;
	senderDisplayName: string;
	content: string;
	createdAt: string;
	clientId: string;
	kind: MessageKind;
}

export interface RoomMember {
	userId: string;
	username: string;
	displayName: string;
	joinedAt: string;
	lastReadMessageId: string | null;
	role: MemberRole;
}

export interface JoinRequest {
	id: string;
	roomId: string;
	roomName: string;
	userId: string;
	username: string;
	displayName: string;
	requestedAt: string;
}

export type ServerFrame =
		| {type: 'WELCOME'; nodeId: string; userId: string; expiresInSeconds: number}
		| {type: 'AUTHED'; expiresInSeconds: number}
		| {type: 'SUBSCRIBED'; roomId: string}
		| {type: 'UNSUBSCRIBED'; roomId: string}
		| {type: 'ACK'; roomId: string; clientId: string; message: ChatMessage}
		| {type: 'MESSAGE'; roomId: string; message: ChatMessage; userId: string}
		| {type: 'MEMBER_JOINED'; roomId: string; member: RoomMember; message: ChatMessage; userId: string}
		| {type: 'MEMBER_LEFT'; roomId: string; message: ChatMessage; userId: string}
		| {type: 'MEMBER_ROLE_CHANGED'; roomId: string; member: RoomMember; userId: string}
		| {type: 'ROOM_UPDATED'; roomId: string; joinApproval: boolean}
		| {type: 'ROOM_DELETED'; roomId: string}
		| {type: 'JOIN_REQUESTED' | 'JOIN_REQUEST_CLOSED' | 'JOIN_APPROVED' | 'JOIN_REJECTED'; roomId: string; userId: string; request: JoinRequest}
		| {type: 'TYPING'; roomId: string; userId: string}
		| {type: 'READ'; roomId: string; userId: string; messageId: string}
		| {type: 'ERROR'; roomId?: string; clientId?: string; code: string; error: string}
		| {type: 'PONG'};

export type ClientFrame =
		| {type: 'AUTH'; accessToken: string}
		| {type: 'SUBSCRIBE'; roomId: string}
		| {type: 'UNSUBSCRIBE'; roomId: string}
		| {type: 'SEND'; roomId: string; content: string; clientId: string}
		| {type: 'TYPING'; roomId: string}
		| {type: 'READ'; roomId: string; messageId: string}
		| {type: 'PING'};
