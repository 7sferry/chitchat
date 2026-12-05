/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type FormEvent, useState} from 'react';
import {Link, Navigate, useLocation, useNavigate} from 'react-router-dom';
import {useAuth} from './authContext';
import {nextPath} from './nextPath';

export function RegisterPage() {
	const {status, register} = useAuth();
	const navigate = useNavigate();
	const location = useLocation();
	const [username, setUsername] = useState('');
	const [displayName, setDisplayName] = useState('');
	const [password, setPassword] = useState('');
	const [error, setError] = useState<string | null>(null);
	const [busy, setBusy] = useState(false);

	if (status === 'authenticated') return <Navigate to={nextPath(location.search)} replace/>;

	async function submit(event: FormEvent) {
		event.preventDefault();
		setBusy(true);
		setError(null);
		try {
			await register(username, displayName, password);
			navigate(nextPath(location.search), {replace: true});
		} catch (e) {
			setError(e instanceof Error ? e.message : 'Registration failed');
		} finally {
			setBusy(false);
		}
	}

	return (
			<div className="auth-page">
				<form className="auth-card" onSubmit={submit}>
					<h1>Create account</h1>
					<label>
						Username
						<input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username"
						       pattern="[A-Za-z0-9_.]{3,30}" title="3-30 letters, digits, '_' or '.'" autoFocus required/>
					</label>
					<label>
						Display name
						<input value={displayName} onChange={(e) => setDisplayName(e.target.value)} maxLength={50} required/>
					</label>
					<label>
						Password
						<input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
						       autoComplete="new-password" minLength={8} maxLength={100} required/>
					</label>
					{error && <p className="error">{error}</p>}
					<button type="submit" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button>
					<p className="muted">Already registered? <Link to={`/login${location.search}`}>Sign in</Link></p>
				</form>
			</div>
	);
}
