/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {httpClient} from '@/core/http/httpClient';
import type {MessagePage, Room, RoomDetail} from './types';

export const roomApi = {
	list: () => httpClient.get<{rooms: Room[]}>('/rooms').then((response) => response.rooms),
	create: (name: string) => httpClient.post<Room>('/rooms', {name}),
	detail: (roomId: string) => httpClient.get<RoomDetail>(`/rooms/${encodeURIComponent(roomId)}`),
	join: (inviteCode: string) => httpClient.post<Room>('/rooms/join', {inviteCode}),
	regenerateInvite: (roomId: string) => httpClient.post<Room>(`/rooms/${encodeURIComponent(roomId)}/invite`),
	leave: (roomId: string) => httpClient.post<void>(`/rooms/${encodeURIComponent(roomId)}/leave`),
	messages: (roomId: string, before?: string) => {
		const query = before ? `?before=${encodeURIComponent(before)}` : '';
		return httpClient.get<MessagePage>(`/rooms/${encodeURIComponent(roomId)}/messages${query}`);
	},
};
