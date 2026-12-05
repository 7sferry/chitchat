/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

let accessToken: string | null = null;

export interface TokenUser {
	userId: string;
	username: string;
	displayName: string;
}

interface JwtPayload {
	sub?: string;
	exp?: number;
	userId?: string;
	displayName?: string;
}

export function getAccessToken(): string | null {
	return accessToken;
}

export function setAccessToken(token: string | null): void {
	accessToken = token;
}

function decodeJwtPayload(token: string): JwtPayload | null {
	const parts = token.split('.');
	if (parts.length !== 3) return null;
	try {
		const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
		const json = new TextDecoder().decode(Uint8Array.from(atob(base64), (c) => c.charCodeAt(0)));
		return JSON.parse(json) as JwtPayload;
	} catch {
		return null;
	}
}

export function isAccessTokenExpired(token: string): boolean {
	const payload = decodeJwtPayload(token);
	if (!payload?.exp) return false;
	return payload.exp * 1000 <= Date.now() + 5000;
}

export function userFromAccessToken(): TokenUser | null {
	if (!accessToken) return null;
	const payload = decodeJwtPayload(accessToken);
	if (!payload?.sub || !payload.userId) return null;
	return {userId: payload.userId, username: payload.sub, displayName: payload.displayName ?? payload.sub};
}
