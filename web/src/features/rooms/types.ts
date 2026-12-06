/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import type {ChatMessage, JoinRequest, MemberRole, RoomMember} from '@/core/realtime/frames';

export interface Room {
	id: string;
	name: string;
	ownerId: string;
	owner: boolean;
	role: MemberRole;
	joinApproval: boolean;
	inviteCode: string | null;
	createdAt: string;
}

export interface RoomDetail {
	room: Room;
	members: RoomMember[];
}

export type JoinRoomResult =
		| {status: 'JOINED'; room: Room}
		| {status: 'PENDING'; request: JoinRequest};

export interface MessagePage {
	messages: ChatMessage[];
	hasMore: boolean;
}

export interface ChatOutletContext {
	rooms: Room[];
	upsertRoom: (room: Room) => void;
	replaceRoom: (room: Room) => void;
	addPendingRequest: (request: JoinRequest) => void;
	removeRoom: (roomId: string) => void;
	markRead: (roomId: string) => void;
}
