/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type FormEvent, useCallback, useEffect, useMemo, useRef, useState} from 'react';
import {NavLink, Outlet, useMatch, useNavigate} from 'react-router-dom';
import {chatSocket} from '@/core/realtime/chatSocket';
import type {JoinRequest} from '@/core/realtime/frames';
import {useAuth} from '@/features/auth/authContext';
import {roomApi} from './roomApi';
import type {ChatOutletContext, Room} from './types';
import {useSocketState} from './useSocketState';

const JOIN_PATH = /\/join\/([^/?#\s]+)/;

function inviteCodeFrom(input: string): string {
	const text = input.trim();
	const fromLink = JOIN_PATH.exec(text)?.[1];
	return fromLink ? decodeURIComponent(fromLink) : text;
}

export function ChatLayout() {
	const {user, logout} = useAuth();
	const navigate = useNavigate();
	const socket = useSocketState();
	const activeRoomId = useMatch('/rooms/:roomId')?.params.roomId ?? null;
	const [rooms, setRooms] = useState<Room[]>([]);
	const [unread, setUnread] = useState<Record<string, number>>({});
	const [name, setName] = useState('');
	const [invite, setInvite] = useState('');
	const [joining, setJoining] = useState(false);
	const [pending, setPending] = useState<JoinRequest[]>([]);
	const [notice, setNotice] = useState<string | null>(null);
	const roomsRef = useRef<Room[]>([]);
	roomsRef.current = rooms;
	const [error, setError] = useState<string | null>(null);

	useEffect(() => {
		chatSocket.start();
		return () => chatSocket.stop();
	}, []);

	useEffect(() => {
		let active = true;
		roomApi.list().then((list) => {
			if (!active) return;
			setRooms(list);
			list.forEach((room) => chatSocket.subscribe(room.id));
		}).catch((e: unknown) => setError(e instanceof Error ? e.message : 'Could not load rooms'));
		roomApi.myRequests().then((requests) => {
			if (active) setPending(requests);
		}).catch(() => undefined);
		return () => {
			active = false;
		};
	}, []);

	const upsertRoom = useCallback((room: Room) => {
		setRooms((current) => [room, ...current.filter((existing) => existing.id !== room.id)]);
		chatSocket.subscribe(room.id);
	}, []);

	const replaceRoom = useCallback((room: Room) => {
		setRooms((current) => current.map((existing) => (existing.id === room.id ? room : existing)));
	}, []);

	const addPendingRequest = useCallback((request: JoinRequest) => {
		setPending((current) => [request, ...current.filter((existing) => existing.id !== request.id)]);
		setNotice(`Request sent to "${request.roomName}". An admin needs to approve it.`);
	}, []);

	useEffect(() => chatSocket.onFrame((frame) => {
		if (frame.type === 'MESSAGE' && frame.message.kind === 'TEXT' && frame.roomId !== activeRoomId
				&& frame.message.senderId !== user?.userId) {
			setUnread((current) => ({...current, [frame.roomId]: (current[frame.roomId] ?? 0) + 1}));
		}
		if (frame.type === 'MEMBER_LEFT' && frame.userId === user?.userId) {
			setRooms((current) => current.filter((room) => room.id !== frame.roomId));
		}
		if (frame.type === 'ROOM_UPDATED') {
			setRooms((current) => current.map((room) => (room.id === frame.roomId ? {...room, joinApproval: frame.joinApproval} : room)));
		}
		if (frame.type === 'ROOM_DELETED') {
			const deleted = roomsRef.current.find((room) => room.id === frame.roomId);
			if (deleted) setNotice(`"${deleted.name}" was deleted by its super admin.`);
			setRooms((current) => current.filter((room) => room.id !== frame.roomId));
			chatSocket.unsubscribe(frame.roomId);
			if (frame.roomId === activeRoomId) navigate('/', {replace: true});
		}
		if (frame.type === 'MEMBER_ROLE_CHANGED' && frame.userId === user?.userId) {
			void roomApi.detail(frame.roomId).then((detail) => replaceRoom(detail.room)).catch(() => undefined);
		}
		if ((frame.type === 'JOIN_APPROVED' || frame.type === 'JOIN_REJECTED') && frame.userId === user?.userId) {
			setPending((current) => current.filter((request) => request.id !== frame.request.id));
			if (frame.type === 'JOIN_REJECTED') {
				setNotice(`Your request to join "${frame.request.roomName}" was declined.`);
				return;
			}
			setNotice(`You're in! "${frame.request.roomName}" approved your request.`);
			void roomApi.detail(frame.roomId).then((detail) => upsertRoom(detail.room)).catch(() => undefined);
		}
	}), [activeRoomId, user?.userId, navigate, upsertRoom, replaceRoom]);

	const removeRoom = useCallback((roomId: string) => {
		setRooms((current) => current.filter((room) => room.id !== roomId));
		chatSocket.unsubscribe(roomId);
	}, []);

	const markRead = useCallback((roomId: string) => {
		setUnread((current) => (current[roomId] ? {...current, [roomId]: 0} : current));
	}, []);

	const context = useMemo<ChatOutletContext>(() => ({rooms, upsertRoom, replaceRoom, addPendingRequest, removeRoom, markRead}),
			[rooms, upsertRoom, replaceRoom, addPendingRequest, removeRoom, markRead]);

	async function createRoom(event: FormEvent) {
		event.preventDefault();
		if (!name.trim()) return;
		setError(null);
		try {
			const room = await roomApi.create(name);
			upsertRoom(room);
			setName('');
			navigate(`/rooms/${room.id}`);
		} catch (e) {
			setError(e instanceof Error ? e.message : 'Could not create the room');
		}
	}

	async function joinRoom(event: FormEvent) {
		event.preventDefault();
		const code = inviteCodeFrom(invite);
		if (!code) return;
		setError(null);
		setNotice(null);
		setJoining(true);
		try {
			const result = await roomApi.join(code);
			setInvite('');
			if (result.status === 'PENDING') {
				addPendingRequest(result.request);
				return;
			}
			upsertRoom(result.room);
			navigate(`/rooms/${result.room.id}`);
		} catch (e) {
			setError(e instanceof Error ? e.message : 'Could not join the room');
		} finally {
			setJoining(false);
		}
	}

	return (
			<div className="chat-layout">
				<aside className="sidebar">
					<header className="sidebar-header">
						<div>
							<strong>{user?.displayName}</strong>
							<div className="muted small">@{user?.username}</div>
						</div>
						<button className="ghost" onClick={() => void logout()}>Log out</button>
					</header>
					<div className={`status status-${socket.status}`}>
						<span className="dot"/>
						{socket.status === 'open' ? `Connected to ${socket.nodeId}` : socket.status === 'connecting' ? 'Connecting…' : 'Offline'}
					</div>
					<form className="create-room" onSubmit={createRoom}>
						<input placeholder="New room name" value={name} maxLength={60} onChange={(e) => setName(e.target.value)}/>
						<button type="submit" disabled={!name.trim()}>Create</button>
					</form>
					<form className="join-room" onSubmit={joinRoom}>
						<input placeholder="Invite link or code" value={invite} onChange={(e) => setInvite(e.target.value)}/>
						<button type="submit" disabled={!invite.trim() || joining}>{joining ? 'Joining…' : 'Join'}</button>
					</form>
					{error && <p className="error small">{error}</p>}
					{notice && (
							<p className="notice small">
								{notice} <button className="link" onClick={() => setNotice(null)}>Dismiss</button>
							</p>
					)}
					<nav className="room-list">
						{rooms.length === 0 && <p className="muted small">No rooms yet. Create one, or paste an invite link or code above.</p>}
						{rooms.map((room) => (
								<NavLink key={room.id} to={`/rooms/${room.id}`} className="room-link">
									<span className="room-name">{room.name}</span>
									{!!unread[room.id] && <span className="badge">{unread[room.id]}</span>}
								</NavLink>
						))}
						{pending.length > 0 && <div className="muted small pending-title">Waiting for approval</div>}
						{pending.map((request) => (
								<div key={request.id} className="room-link pending-room" title="An admin of this room needs to approve you">
									<span className="room-name">{request.roomName}</span>
									<span className="muted small">pending</span>
								</div>
						))}
					</nav>
				</aside>
				<main className="main">
					<Outlet context={context}/>
				</main>
			</div>
	);
}
