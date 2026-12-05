/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import type {ReactNode} from 'react';
import {Navigate, useLocation} from 'react-router-dom';
import {useAuth} from './authContext';

export function RequireAuth({children}: {children: ReactNode}) {
	const {status} = useAuth();
	const location = useLocation();
	if (status === 'loading') return <div className="splash">Loading…</div>;
	if (status === 'anonymous') {
		const next = encodeURIComponent(location.pathname + location.search);
		return <Navigate to={`/login?next=${next}`} replace/>;
	}
	return <>{children}</>;
}
