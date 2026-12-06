/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {getAccessToken} from '@/core/auth/tokenStore';
import {env} from '@/core/config/env';
import {httpClient} from '@/core/http/httpClient';

export const authApi = {
	register: (username: string, displayName: string, password: string) =>
			httpClient.post<{id: string}>('/auth/register', {username, displayName, password}),
	login: (username: string, password: string) =>
			httpClient.post<{accessToken: string}>('/auth/login', {username, password}),
	logout: () => {
		const accessToken = getAccessToken();
		return fetch(`${env.apiBaseUrl}/auth/logout`, {
			method: 'POST',
			credentials: 'include',
			headers: accessToken ? {Authorization: `Bearer ${accessToken}`} : undefined,
		});
	},
};
