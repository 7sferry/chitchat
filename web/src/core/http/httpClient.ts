/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {env} from '@/core/config/env';
import {getAccessToken, isAccessTokenExpired} from '@/core/auth/tokenStore';
import {refreshAccessToken} from '@/core/auth/refreshAccessToken';
import {HttpError} from './HttpError';

interface RequestOptions {
	method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
	body?: unknown;
	signal?: AbortSignal;
}

const AUTH_PATH_PREFIX = '/auth/';

async function resolveAccessToken(path: string): Promise<string | null> {
	if (path.startsWith(AUTH_PATH_PREFIX)) return null;
	const token = getAccessToken();
	if (token && !isAccessTokenExpired(token)) return token;
	return refreshAccessToken();
}

async function readErrorBody(response: Response): Promise<Record<string, unknown> | undefined> {
	const text = await response.text().catch(() => '');
	try {
		const body = JSON.parse(text) as unknown;
		return body !== null && typeof body === 'object' ? body as Record<string, unknown> : undefined;
	} catch {
		return undefined;
	}
}

function errorMessage(status: number, body: Record<string, unknown> | undefined): string {
	const detail = body?.detail;
	if (status >= 400 && status < 500 && typeof detail === 'string' && detail.trim() !== '') return detail;
	if (status >= 400 && status < 500) return `Request was rejected (${status}).`;
	return `Server error (${status}). Please try again.`;
}

async function request<T>(path: string, options: RequestOptions = {}, isRetry = false): Promise<T> {
	const token = await resolveAccessToken(path);
	const controller = new AbortController();
	const timeout = setTimeout(() => controller.abort(), env.apiTimeoutMs);
	try {
		const headers: Record<string, string> = {'Content-Type': 'application/json'};
		if (token) headers.Authorization = `Bearer ${token}`;
		const response = await fetch(`${env.apiBaseUrl}${path}`, {
			method: options.method ?? 'GET',
			headers,
			body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
			credentials: 'include',
			signal: options.signal ?? controller.signal,
		});
		if (response.status === 401 && !isRetry && !path.startsWith(AUTH_PATH_PREFIX)) {
			const renewed = await refreshAccessToken();
			if (renewed) return await request<T>(path, options, true);
		}
		if (!response.ok) {
			const body = await readErrorBody(response);
			throw new HttpError(response.status, errorMessage(response.status, body), body);
		}
		if (response.status === 204) return undefined as T;
		const text = await response.text();
		return (text ? JSON.parse(text) : undefined) as T;
	} finally {
		clearTimeout(timeout);
	}
}

export const httpClient = {
	get: <T>(path: string, signal?: AbortSignal) => request<T>(path, {method: 'GET', signal}),
	post: <T>(path: string, body?: unknown, signal?: AbortSignal) => request<T>(path, {method: 'POST', body, signal}),
	put: <T>(path: string, body?: unknown) => request<T>(path, {method: 'PUT', body}),
	patch: <T>(path: string, body?: unknown) => request<T>(path, {method: 'PATCH', body}),
	delete: <T>(path: string) => request<T>(path, {method: 'DELETE'}),
};
