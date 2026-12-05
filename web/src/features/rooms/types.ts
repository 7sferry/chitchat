/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import type {ChatMessage, RoomMember} from '@/core/realtime/frames';

export interface Room {
	id: string;
	name: string;
	ownerId: string;
	owner: boolean;
	inviteCode: string | null;
	createdAt: string;
}

export interface RoomDetail {
	room: Room;
	members: RoomMember[];
}

export interface MessagePage {
	messages: ChatMessage[];
	hasMore: boolean;
}

export interface ChatOutletContext {
	rooms: Room[];
	upsertRoom: (room: Room) => void;
	removeRoom: (roomId: string) => void;
	markRead: (roomId: string) => void;
}
