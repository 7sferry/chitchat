/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type FormEvent, useState} from 'react';
import {Link, Navigate, useLocation, useNavigate} from 'react-router-dom';
import {useAuth} from './authContext';
import {nextPath} from './nextPath';

export function LoginPage() {
	const {status, login} = useAuth();
	const navigate = useNavigate();
	const location = useLocation();
	const [username, setUsername] = useState('');
	const [password, setPassword] = useState('');
	const [error, setError] = useState<string | null>(null);
	const [busy, setBusy] = useState(false);

	if (status === 'authenticated') return <Navigate to={nextPath(location.search)} replace/>;

	async function submit(event: FormEvent) {
		event.preventDefault();
		setBusy(true);
		setError(null);
		try {
			await login(username, password);
			navigate(nextPath(location.search), {replace: true});
		} catch (e) {
			setError(e instanceof Error ? e.message : 'Login failed');
		} finally {
			setBusy(false);
		}
	}

	return (
			<div className="auth-page">
				<form className="auth-card" onSubmit={submit}>
					<h1>Chitchat</h1>
					<p className="muted">Sign in to continue</p>
					<label>
						Username
						<input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" autoFocus required/>
					</label>
					<label>
						Password
						<input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
						       autoComplete="current-password" required/>
					</label>
					{error && <p className="error">{error}</p>}
					<button type="submit" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
					<p className="muted">No account? <Link to={`/register${location.search}`}>Create one</Link></p>
				</form>
			</div>
	);
}
