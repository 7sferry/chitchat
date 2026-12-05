/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {env} from '@/core/config/env';
import {setAccessToken} from './tokenStore';
import {emitSessionExpired} from './sessionEvents';

interface RefreshResponse {
	accessToken: string;
}

const REFRESH_ENDPOINT = '/auth/refresh';

let refreshInFlight: Promise<string | null> | null = null;

export function refreshAccessToken(): Promise<string | null> {
	if (!refreshInFlight) {
		refreshInFlight = doRefresh().finally(() => {
			refreshInFlight = null;
		});
	}
	return refreshInFlight;
}

async function doRefresh(): Promise<string | null> {
	const controller = new AbortController();
	const timeout = setTimeout(() => controller.abort(), env.apiTimeoutMs);
	try {
		const response = await fetch(`${env.apiBaseUrl}${REFRESH_ENDPOINT}`, {
			method: 'POST',
			credentials: 'include',
			signal: controller.signal,
		});
		if (!response.ok) {
			setAccessToken(null);
			if (response.status === 401) emitSessionExpired();
			return null;
		}
		const data = (await response.json()) as RefreshResponse;
		setAccessToken(data.accessToken);
		return data.accessToken;
	} catch {
		setAccessToken(null);
		return null;
	} finally {
		clearTimeout(timeout);
	}
}
