/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {httpClient} from '@/core/http/httpClient';
import type {JoinRequest, RoomMember} from '@/core/realtime/frames';
import type {JoinRoomResult, MessagePage, Room, RoomDetail} from './types';

export const PAGE_SIZE = 50;

export const roomApi = {
	list: () => httpClient.get<{rooms: Room[]}>('/rooms').then((response) => response.rooms),
	create: (name: string) => httpClient.post<Room>('/rooms', {name}),
	detail: (roomId: string) => httpClient.get<RoomDetail>(`/rooms/${encodeURIComponent(roomId)}`),
	join: (inviteCode: string) => httpClient.post<JoinRoomResult>('/rooms/join', {inviteCode}),
	remove: (roomId: string) => httpClient.delete<void>(`/rooms/${encodeURIComponent(roomId)}`),
	updateSettings: (roomId: string, joinApproval: boolean) =>
			httpClient.patch<Room>(`/rooms/${encodeURIComponent(roomId)}`, {joinApproval}),
	setAdmin: (roomId: string, userId: string, admin: boolean) => {
		const path = `/rooms/${encodeURIComponent(roomId)}/admins/${encodeURIComponent(userId)}`;
		return admin ? httpClient.put<RoomMember>(path) : httpClient.delete<RoomMember>(path);
	},
	requests: (roomId: string) => httpClient.get<{requests: JoinRequest[]}>(`/rooms/${encodeURIComponent(roomId)}/requests`)
			.then((response) => response.requests),
	myRequests: () => httpClient.get<{requests: JoinRequest[]}>('/rooms/requests').then((response) => response.requests),
	resolveRequest: (roomId: string, requestId: string, approve: boolean) =>
			httpClient.post<void>(`/rooms/${encodeURIComponent(roomId)}/requests/${encodeURIComponent(requestId)}/${approve ? 'approve' : 'reject'}`),
	regenerateInvite: (roomId: string) => httpClient.post<Room>(`/rooms/${encodeURIComponent(roomId)}/invite`),
	leave: (roomId: string) => httpClient.post<void>(`/rooms/${encodeURIComponent(roomId)}/leave`),
	messages: (roomId: string, before?: string) => {
		const query = new URLSearchParams({limit: String(PAGE_SIZE)});
		if (before) query.set('before', before);
		return httpClient.get<MessagePage>(`/rooms/${encodeURIComponent(roomId)}/messages?${query.toString()}`);
	},
};
