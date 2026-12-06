/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {useState} from 'react';
import {useNavigate, useOutletContext, useParams} from 'react-router-dom';
import {roomApi} from './roomApi';
import type {ChatOutletContext} from './types';

export function JoinRoomPage() {
	const {code = ''} = useParams();
	const navigate = useNavigate();
	const {upsertRoom, addPendingRequest} = useOutletContext<ChatOutletContext>();
	const [error, setError] = useState<string | null>(null);
	const [busy, setBusy] = useState(false);

	async function join() {
		setBusy(true);
		setError(null);
		try {
			const result = await roomApi.join(code);
			if (result.status === 'PENDING') {
				addPendingRequest(result.request);
				navigate('/', {replace: true});
				return;
			}
			upsertRoom(result.room);
			navigate(`/rooms/${result.room.id}`, {replace: true});
		} catch (e) {
			setError(e instanceof Error ? e.message : 'Could not join the room');
		} finally {
			setBusy(false);
		}
	}

	return (
			<div className="empty">
				<h2>You've been invited to a room</h2>
				<p className="muted">Invite code <code>{code}</code></p>
				{error && <p className="error">{error}</p>}
				<button onClick={() => void join()} disabled={busy}>{busy ? 'Joining…' : 'Join room'}</button>
			</div>
	);
}
