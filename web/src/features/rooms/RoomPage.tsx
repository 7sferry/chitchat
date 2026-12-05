/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {type ChangeEvent, type FormEvent, type KeyboardEvent, useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState} from 'react';
import {useNavigate, useOutletContext, useParams} from 'react-router-dom';
import {chatSocket} from '@/core/realtime/chatSocket';
import type {ChatMessage, RoomMember} from '@/core/realtime/frames';
import {HttpError} from '@/core/http/HttpError';
import {useAuth} from '@/features/auth/authContext';
import {roomApi} from './roomApi';
import type {ChatOutletContext, Room} from './types';

interface DisplayMessage extends ChatMessage {
	pending?: boolean;
	queued?: boolean;
	failed?: string;
}

const TYPING_SEND_INTERVAL_MS = 3000;
const TYPING_SHOW_MS = 5000;
const LOAD_OLDER_THRESHOLD_PX = 150;

function compareMessages(a: DisplayMessage, b: DisplayMessage): number {
	if (!!a.pending !== !!b.pending) return a.pending ? 1 : -1;
	return a.pending ? a.createdAt.localeCompare(b.createdAt) : a.id.localeCompare(b.id);
}

function mergeMessages(current: DisplayMessage[], incoming: ChatMessage[]): DisplayMessage[] {
	const confirmed = new Set(incoming.map((message) => message.clientId));
	const byId = new Map<string, DisplayMessage>();
	for (const message of current) {
		if (!(message.pending && confirmed.has(message.clientId))) byId.set(message.id, message);
	}
	for (const message of incoming) byId.set(message.id, message);
	return [...byId.values()].sort(compareMessages);
}

function laterId(a: string | null, b: string | null): string | null {
	if (!a) return b;
	if (!b) return a;
	return a.localeCompare(b) >= 0 ? a : b;
}

function formatTime(iso: string): string {
	return new Date(iso).toLocaleTimeString([], {hour: '2-digit', minute: '2-digit'});
}

function listNames(names: string[]): string {
	if (names.length <= 2) return names.join(' and ');
	if (names.length === 3) return `${names[0]}, ${names[1]} and ${names[2]}`;
	return `${names.slice(0, 2).join(', ')} and ${names.length - 2} others`;
}

function typingText(names: string[]): string {
	if (names.length === 0) return '';
	if (names.length === 1) return `${names[0]} is typing…`;
	if (names.length <= 3) return `${listNames(names)} are typing…`;
	return 'Several people are typing…';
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
	const [loadingOlder, setLoadingOlder] = useState(false);
	const [loadError, setLoadError] = useState<string | null>(null);
	const [draft, setDraft] = useState('');
	const [showMembers, setShowMembers] = useState(false);
	const [copied, setCopied] = useState(false);
	const [typingUntil, setTypingUntil] = useState<Record<string, number>>({});
	const listRef = useRef<HTMLDivElement>(null);
	const stickToBottom = useRef(true);
	const outbox = useRef(new Map<string, string>());
	const messagesRef = useRef<DisplayMessage[]>([]);
	const hasMoreRef = useRef(false);
	const loadingOlderRef = useRef(false);
	const scrollAnchor = useRef<{height: number; top: number} | null>(null);
	const lastTypingSent = useRef(0);
	const lastReadSent = useRef<string | null>(null);
	const currentRoom = useRef(roomId);

	messagesRef.current = messages;
	hasMoreRef.current = hasMore;
	currentRoom.current = roomId;

	const receive = useCallback((incoming: ChatMessage[]) => {
		for (const message of incoming) outbox.current.delete(message.clientId);
		setMessages((current) => mergeMessages(current, incoming));
	}, []);

	const reportRead = useCallback(() => {
		if (document.visibilityState !== 'visible' || !stickToBottom.current) return;
		const latest = messagesRef.current.findLast((m) => !m.pending);
		if (!latest || laterId(lastReadSent.current, latest.id) === lastReadSent.current) return;
		if (chatSocket.markRead(roomId, latest.id)) lastReadSent.current = latest.id;
	}, [roomId]);

	const loadLatest = useCallback(async () => {
		const [detail, page] = await Promise.all([roomApi.detail(roomId), roomApi.messages(roomId)]);
		setMembers(detail.members);
		receive(page.messages);
		setHasMore((current) => current || page.hasMore);
	}, [roomId, receive]);

	const loadOlder = useCallback(async () => {
		const oldest = messagesRef.current.find((m) => !m.pending);
		const list = listRef.current;
		if (!oldest || !list || loadingOlderRef.current || !hasMoreRef.current) return;
		const requestedFor = roomId;
		loadingOlderRef.current = true;
		setLoadingOlder(true);
		try {
			const page = await roomApi.messages(roomId, oldest.id);
			if (currentRoom.current !== requestedFor) return;
			scrollAnchor.current = {height: list.scrollHeight, top: list.scrollTop};
			stickToBottom.current = false;
			receive(page.messages);
			setHasMore(page.hasMore);
		} finally {
			loadingOlderRef.current = false;
			setLoadingOlder(false);
		}
	}, [roomId, receive]);

	const flushOutbox = useCallback(() => {
		const written = new Set<string>();
		for (const [clientId, content] of outbox.current) {
			if (chatSocket.send(roomId, content, clientId)) written.add(clientId);
		}
		if (written.size === 0) return;
		setMessages((current) => current.map((m) => (m.pending && written.has(m.clientId) ? {...m, queued: false} : m)));
	}, [roomId]);

	useEffect(() => {
		let active = true;
		setRoom(null);
		setMembers([]);
		setMessages([]);
		setHasMore(false);
		setLoadingOlder(false);
		setLoadError(null);
		setTypingUntil({});
		stickToBottom.current = true;
		scrollAnchor.current = null;
		loadingOlderRef.current = false;
		lastTypingSent.current = 0;
		lastReadSent.current = null;
		outbox.current.clear();
		Promise.all([roomApi.detail(roomId), roomApi.messages(roomId)])
				.then(([detail, page]) => {
					if (!active) return;
					setRoom(detail.room);
					setMembers(detail.members);
					lastReadSent.current = detail.members.find((m) => m.userId === user?.userId)?.lastReadMessageId ?? null;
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
	}, [roomId, markRead, user?.userId]);

	useEffect(() => chatSocket.onFrame((frame) => {
		switch (frame.type) {
			case 'WELCOME':
				void loadLatest().catch(() => undefined).finally(() => {
					flushOutbox();
					reportRead();
				});
				break;
			case 'MESSAGE':
				if (frame.roomId !== roomId) return;
				receive([frame.message]);
				setTypingUntil(({[frame.message.senderId]: _, ...rest}) => rest);
				markRead(roomId);
				break;
			case 'ACK':
				if (frame.roomId !== roomId) return;
				receive([frame.message]);
				break;
			case 'ERROR': {
				const clientId = frame.clientId;
				if (!clientId || !outbox.current.delete(clientId)) return;
				setMessages((current) => current.map((m) => (m.pending && m.clientId === clientId ? {...m, failed: frame.error} : m)));
				break;
			}
			case 'MEMBER_JOINED':
				if (frame.roomId !== roomId) return;
				setMembers((current) => [...current.filter((m) => m.userId !== frame.member.userId), frame.member]);
				receive([frame.message]);
				break;
			case 'MEMBER_LEFT':
				if (frame.roomId !== roomId) return;
				if (frame.userId === user?.userId) {
					navigate('/', {replace: true});
					return;
				}
				setMembers((current) => current.filter((m) => m.userId !== frame.userId));
				setTypingUntil(({[frame.userId]: _, ...rest}) => rest);
				receive([frame.message]);
				break;
			case 'TYPING':
				if (frame.roomId !== roomId || frame.userId === user?.userId) return;
				setTypingUntil((current) => ({...current, [frame.userId]: Date.now() + TYPING_SHOW_MS}));
				break;
			case 'READ':
				if (frame.roomId !== roomId) return;
				setMembers((current) => current.map((m) => (m.userId === frame.userId
						? {...m, lastReadMessageId: laterId(m.lastReadMessageId, frame.messageId)} : m)));
				break;
		}
	}), [roomId, user?.userId, navigate, markRead, loadLatest, receive, flushOutbox, reportRead]);

	useEffect(() => {
		if (Object.keys(typingUntil).length === 0) return;
		const timer = setInterval(() => {
			const now = Date.now();
			setTypingUntil((current) => {
				const alive = Object.entries(current).filter(([, until]) => until > now);
				return alive.length === Object.keys(current).length ? current : Object.fromEntries(alive);
			});
		}, 1000);
		return () => clearInterval(timer);
	}, [typingUntil]);

	useEffect(() => {
		const onVisible = () => reportRead();
		document.addEventListener('visibilitychange', onVisible);
		window.addEventListener('focus', onVisible);
		return () => {
			document.removeEventListener('visibilitychange', onVisible);
			window.removeEventListener('focus', onVisible);
		};
	}, [reportRead]);

	useLayoutEffect(() => {
		const list = listRef.current;
		if (!list) return;
		if (scrollAnchor.current) {
			list.scrollTop = list.scrollHeight - scrollAnchor.current.height + scrollAnchor.current.top;
			scrollAnchor.current = null;
		} else if (stickToBottom.current) {
			list.scrollTop = list.scrollHeight;
		}
	}, [messages]);

	useEffect(() => {
		reportRead();
		const list = listRef.current;
		if (list && hasMore && list.scrollHeight <= list.clientHeight + LOAD_OLDER_THRESHOLD_PX) void loadOlder();
	}, [messages, hasMore, reportRead, loadOlder]);

	function onScroll() {
		const list = listRef.current;
		if (!list) return;
		stickToBottom.current = list.scrollHeight - list.scrollTop - list.clientHeight < 80;
		if (stickToBottom.current) reportRead();
		if (list.scrollTop < LOAD_OLDER_THRESHOLD_PX) void loadOlder();
	}

	function onDraftChange(event: ChangeEvent<HTMLTextAreaElement>) {
		setDraft(event.target.value);
		const now = Date.now();
		if (event.target.value.trim() && now - lastTypingSent.current > TYPING_SEND_INTERVAL_MS && chatSocket.typing(roomId)) {
			lastTypingSent.current = now;
		}
	}

	function send(event?: FormEvent) {
		event?.preventDefault();
		const content = draft.trim();
		if (!content || !user) return;
		const clientId = crypto.randomUUID();
		outbox.current.set(clientId, content);
		const written = chatSocket.send(roomId, content, clientId);
		stickToBottom.current = true;
		lastTypingSent.current = 0;
		setMessages((current) => [...current, {
			id: `pending-${clientId}`,
			clientId,
			roomId,
			senderId: user.userId,
			senderUsername: user.username,
			senderDisplayName: user.displayName,
			content,
			createdAt: new Date().toISOString(),
			kind: 'TEXT',
			pending: true,
			queued: !written,
		}]);
		setDraft('');
	}

	function retry(message: DisplayMessage) {
		outbox.current.set(message.clientId, message.content);
		const written = chatSocket.send(roomId, message.content, message.clientId);
		setMessages((current) => current.map((m) => (m.clientId === message.clientId && m.pending
				? {...m, failed: undefined, queued: !written} : m)));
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

	const others = useMemo(() => members.filter((m) => m.userId !== user?.userId), [members, user?.userId]);
	const typingNames = useMemo(() => others.filter((m) => typingUntil[m.userId]).map((m) => m.displayName),
			[others, typingUntil]);
	const lastOwnId = useMemo(() => messages.findLast((m) => !m.pending && m.kind === 'TEXT' && m.senderId === user?.userId)?.id,
			[messages, user?.userId]);

	function readersOf(message: DisplayMessage): RoomMember[] {
		return others.filter((m) => m.lastReadMessageId && m.lastReadMessageId.localeCompare(message.id) >= 0);
	}

	function ownStatus(message: DisplayMessage) {
		const readers = readersOf(message);
		const all = others.length > 0 && readers.length === others.length;
		const title = readers.length ? `Read by ${listNames(readers.map((m) => m.displayName))}` : 'Sent';
		const seen = message.id !== lastOwnId || readers.length === 0 ? null
				: all && others.length > 1 ? 'Seen by everyone' : `Seen by ${listNames(readers.map((m) => m.displayName))}`;
		return (
				<>
					{formatTime(message.createdAt)}{' '}
					<span className={`ticks ${all ? 'read' : ''}`} title={title}>{readers.length ? '✓✓' : '✓'}</span>
					{seen && <span className="seen"> · {seen}</span>}
				</>
		);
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
					{loadingOlder && <p className="muted center small">Loading older messages…</p>}
					{!hasMore && messages.length > 0 && <p className="muted center small">This is the start of the conversation</p>}
					{messages.length === 0 && <p className="muted center">No messages yet. Say hi!</p>}
					{messages.map((message) => {
						if (message.kind !== 'TEXT') {
							return (
									<div key={message.id} className="system">
										{message.senderDisplayName} {message.kind === 'JOINED' ? 'joined' : 'left'} the room · {formatTime(message.createdAt)}
									</div>
							);
						}
						const mine = message.senderId === user?.userId;
						return (
								<div key={message.id} className={`message ${mine ? 'mine' : ''} ${message.pending ? 'pending' : ''}`}>
									{!mine && <div className="sender">{message.senderDisplayName}</div>}
									<div className="bubble">{message.content}</div>
									<div className="meta">
										{message.failed ? (
												<>
													<span className="error">{message.failed}</span>{' '}
													<button className="link" onClick={() => retry(message)}>Retry</button>
												</>
										) : message.queued ? 'Waiting for connection…' : message.pending ? 'Sending…'
												: mine ? ownStatus(message) : formatTime(message.createdAt)}
									</div>
								</div>
						);
					})}
				</div>
				<div className="typing muted small">{typingText(typingNames)}</div>
				<form className="composer" onSubmit={send}>
					<textarea value={draft} onChange={onDraftChange} onKeyDown={onKeyDown}
					          placeholder="Write a message… (Enter to send, Shift+Enter for a new line)" maxLength={2000} rows={2}/>
					<button type="submit" disabled={!draft.trim()}>Send</button>
				</form>
			</div>
	);
}
