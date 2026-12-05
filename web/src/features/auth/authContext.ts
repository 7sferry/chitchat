/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {createContext, useContext} from 'react';
import type {TokenUser} from '@/core/auth/tokenStore';

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous';

export interface AuthContextValue {
	status: AuthStatus;
	user: TokenUser | null;
	login: (username: string, password: string) => Promise<void>;
	register: (username: string, displayName: string, password: string) => Promise<void>;
	logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
	const value = useContext(AuthContext);
	if (!value) throw new Error('useAuth must be used inside AuthProvider');
	return value;
}
