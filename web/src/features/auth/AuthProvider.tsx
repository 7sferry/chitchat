/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type ReactNode, useCallback, useEffect, useMemo, useState} from 'react';
import {setAccessToken, type TokenUser, userFromAccessToken} from '@/core/auth/tokenStore';
import {refreshAccessToken} from '@/core/auth/refreshAccessToken';
import {onSessionExpired} from '@/core/auth/sessionEvents';
import {chatSocket} from '@/core/realtime/chatSocket';
import {authApi} from './authApi';
import {AuthContext, type AuthContextValue, type AuthStatus} from './authContext';

export function AuthProvider({children}: {children: ReactNode}) {
	const [status, setStatus] = useState<AuthStatus>('loading');
	const [user, setUser] = useState<TokenUser | null>(null);

	const becomeAnonymous = useCallback(() => {
		setAccessToken(null);
		chatSocket.stop();
		setUser(null);
		setStatus('anonymous');
	}, []);

	useEffect(() => {
		let active = true;
		void refreshAccessToken().then((token) => {
			if (!active) return;
			const restored = token ? userFromAccessToken() : null;
			setUser(restored);
			setStatus(restored ? 'authenticated' : 'anonymous');
		});
		const unsubscribe = onSessionExpired(becomeAnonymous);
		return () => {
			active = false;
			unsubscribe();
		};
	}, [becomeAnonymous]);

	const login = useCallback(async (username: string, password: string) => {
		const {accessToken} = await authApi.login(username, password);
		setAccessToken(accessToken);
		setUser(userFromAccessToken());
		setStatus('authenticated');
	}, []);

	const register = useCallback(async (username: string, displayName: string, password: string) => {
		await authApi.register(username, displayName, password);
		await login(username, password);
	}, [login]);

	const logout = useCallback(async () => {
		await authApi.logout().catch(() => undefined);
		becomeAnonymous();
	}, [becomeAnonymous]);

	const value = useMemo<AuthContextValue>(() => ({status, user, login, register, logout}),
			[status, user, login, register, logout]);

	return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
