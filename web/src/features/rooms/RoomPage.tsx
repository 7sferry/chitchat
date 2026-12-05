/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type FormEvent, type KeyboardEvent, useCallback, useEffect, useLayoutEffect, useRef, useState} from 'react';
import {useNavigate, useOutletContext, useParams} from 'react-router-dom';
import {chatSocket} from '@/core/realtime/chatSocket';
import type {ChatMessage, RoomMember} from '@/core/realtime/frames';
import {HttpError} from '@/core/http/HttpError';
import {useAuth} from '@/features/auth/authContext';
import {roomApi} from './roomApi';
import type {ChatOutletContext, Room} from './types';

interface DisplayMessage extends ChatMessage {
	pending?: boolean;
	failed?: string;
	clientId?: string;
}

function mergeMessages(current: DisplayMessage[], incoming: ChatMessage[]): DisplayMessage[] {
	const byId = new Map<string, DisplayMessage>();
	for (const message of current) byId.set(message.id, message);
	for (const message of incoming) byId.set(message.id, message);
	return [...byId.values()].sort((a, b) => (a.pending === b.pending ? a.id.localeCompare(b.id) : a.pending ? 1 : -1));
}

function formatTime(iso: string): string {
	return new Date(iso).toLocaleTimeString([], {hour: '2-digit', minute: '2-digit'});
}

export function RoomPage() {
	const {roomId = ''} = useParams();
	const navigate = useNavigate();
	const {user} = useAuth();
	const {upsertRoom, removeRoom, markRead} = useOutletContext<ChatOutletContext>();
	const [room, setRoom] = useState<Room | null>(null);
	const [members, setMembers] = useState<RoomMember[]>([]);
	const [messages, setMessages] = useState<DisplayMessage[]>([]);
	const [hasMore, setHasMore] = useState(false);
	const [loadError, setLoadError] = useState<string | null>(null);
	const [draft, setDraft] = useState('');
	const [showMembers, setShowMembers] = useState(false);
	const [copied, setCopied] = useState(false);
	const listRef = useRef<HTMLDivElement>(null);
	const stickToBottom = useRef(true);

	const loadLatest = useCallback(async () => {
		const page = await roomApi.messages(roomId);
		setMessages((current) => mergeMessages(current, page.messages));
		setHasMore((current) => current || page.hasMore);
	}, [roomId]);

	useEffect(() => {
		let active = true;
		setRoom(null);
		setMembers([]);
		setMessages([]);
		setHasMore(false);
		setLoadError(null);
		stickToBottom.current = true;
		Promise.all([roomApi.detail(roomId), roomApi.messages(roomId)])
				.then(([detail, page]) => {
					if (!active) return;
					setRoom(detail.room);
					setMembers(detail.members);
					setMessages(page.messages);
					setHasMore(page.hasMore);
					chatSocket.subscribe(roomId);
				})
				.catch((e: unknown) => {
					if (!active) return;
					setLoadError(e instanceof HttpError && e.status === 404 ? 'Room not found or you are not a member.' :
							e instanceof Error ? e.message : 'Could not load the room');
				});
		markRead(roomId);
		return () => {
			active = false;
		};
	}, [roomId, markRead]);

	useEffect(() => chatSocket.onFrame((frame) => {
		switch (frame.type) {
			case 'WELCOME':
				void loadLatest().catch(() => undefined);
				break;
			case 'MESSAGE':
				if (frame.roomId !== roomId) return;
				setMessages((current) => mergeMessages(current, [frame.message]));
				markRead(roomId);
				break;
			case 'ACK':
				if (frame.roomId !== roomId) return;
				setMessages((current) => mergeMessages(current.filter((m) => m.clientId !== frame.clientId), [frame.message]));
				break;
			case 'ERROR':
				if (!frame.clientId) return;
				setMessages((current) => current.map((m) => (m.clientId === frame.clientId ? {...m, failed: frame.error} : m)));
				break;
			case 'MEMBER_JOINED':
				if (frame.roomId !== roomId) return;
				setMembers((current) => [...current.filter((m) => m.userId !== frame.member.userId), frame.member]);
				break;
			case 'MEMBER_LEFT':
				if (frame.roomId !== roomId) return;
				if (frame.userId === user?.userId) {
					navigate('/', {replace: true});
					return;
				}
				setMembers((current) => current.filter((m) => m.userId !== frame.userId));
				break;
		}
	}), [roomId, user?.userId, navigate, markRead, loadLatest]);

	useLayoutEffect(() => {
		const list = listRef.current;
		if (list && stickToBottom.current) list.scrollTop = list.scrollHeight;
	}, [messages]);

	function onScroll() {
		const list = listRef.current;
		if (list) stickToBottom.current = list.scrollHeight - list.scrollTop - list.clientHeight < 80;
	}

	async function loadOlder() {
		const oldest = messages.find((m) => !m.pending);
		if (!oldest) return;
		const list = listRef.current;
		const previousHeight = list?.scrollHeight ?? 0;
		const page = await roomApi.messages(roomId, oldest.id);
		stickToBottom.current = false;
		setMessages((current) => mergeMessages(current, page.messages));
		setHasMore(page.hasMore);
		requestAnimationFrame(() => {
			if (list) list.scrollTop = list.scrollHeight - previousHeight;
		});
	}

	function send(event?: FormEvent) {
		event?.preventDefault();
		const content = draft.trim();
		if (!content || !user) return;
		const clientId = crypto.randomUUID();
		const sent = chatSocket.send(roomId, content, clientId);
		stickToBottom.current = true;
		setMessages((current) => [...current, {
			id: `pending-${clientId}`,
			clientId,
			roomId,
			senderId: user.userId,
			senderUsername: user.username,
			senderDisplayName: user.displayName,
			content,
			createdAt: new Date().toISOString(),
			pending: true,
			failed: sent ? undefined : 'Not connected. Message was not sent.',
		}]);
		setDraft('');
	}

	function onKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
		if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
			event.preventDefault();
			send();
		}
	}

	async function regenerateInvite() {
		const updated = await roomApi.regenerateInvite(roomId);
		setRoom(updated);
		upsertRoom(updated);
	}

	async function leave() {
		if (!window.confirm('Leave this room?')) return;
		await roomApi.leave(roomId);
		removeRoom(roomId);
		navigate('/', {replace: true});
	}

	async function copyInvite(link: string) {
		await navigator.clipboard.writeText(link);
		setCopied(true);
		setTimeout(() => setCopied(false), 1500);
	}

	if (loadError) return <div className="empty"><h2>{loadError}</h2></div>;
	if (!room) return <div className="empty muted">Loading room…</div>;

	const inviteLink = room.inviteCode ? `${window.location.origin}/join/${room.inviteCode}` : null;

	return (
			<div className="room">
				<header className="room-header">
					<div>
						<h2>{room.name}</h2>
						<button className="link" onClick={() => setShowMembers((v) => !v)}>
							{members.length} member{members.length === 1 ? '' : 's'}
						</button>
					</div>
					<div className="room-actions">
						{inviteLink && (
								<>
									<input className="invite" readOnly value={inviteLink} onFocus={(e) => e.target.select()}/>
									<button onClick={() => void copyInvite(inviteLink)}>{copied ? 'Copied' : 'Copy invite'}</button>
									<button className="ghost" title="Old links stop working" onClick={() => void regenerateInvite()}>New link</button>
								</>
						)}
						{!room.owner && <button className="ghost danger" onClick={() => void leave()}>Leave</button>}
					</div>
				</header>
				{showMembers && (
						<ul className="members">
							{members.map((member) => (
									<li key={member.userId}>
										{member.displayName} <span className="muted">@{member.username}</span>
										{member.userId === room.ownerId && <span className="tag">owner</span>}
									</li>
							))}
						</ul>
				)}
				<div className="messages" ref={listRef} onScroll={onScroll}>
					{hasMore && <button className="ghost load-older" onClick={() => void loadOlder()}>Load older messages</button>}
					{messages.length === 0 && <p className="muted center">No messages yet. Say hi!</p>}
					{messages.map((message) => {
						const mine = message.senderId === user?.userId;
						return (
								<div key={message.id} className={`message ${mine ? 'mine' : ''} ${message.pending ? 'pending' : ''}`}>
									{!mine && <div className="sender">{message.senderDisplayName}</div>}
									<div className="bubble">{message.content}</div>
									<div className="meta">
										{message.failed ? <span className="error">{message.failed}</span> :
												message.pending ? 'Sending…' : formatTime(message.createdAt)}
									</div>
								</div>
						);
					})}
				</div>
				<form className="composer" onSubmit={send}>
					<textarea value={draft} onChange={(e) => setDraft(e.target.value)} onKeyDown={onKeyDown}
					          placeholder="Write a message… (Enter to send, Shift+Enter for a new line)" maxLength={2000} rows={2}/>
					<button type="submit" disabled={!draft.trim()}>Send</button>
				</form>
			</div>
	);
}
