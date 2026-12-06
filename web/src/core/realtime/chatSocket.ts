/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {env} from '@/core/config/env';
import {refreshAccessToken} from '@/core/auth/refreshAccessToken';
import {httpClient} from '@/core/http/httpClient';
import type {ClientFrame, ServerFrame} from './frames';

export type SocketStatus = 'idle' | 'connecting' | 'open';

export interface SocketState {
	status: SocketStatus;
	nodeId: string | null;
}

type FrameListener = (frame: ServerFrame) => void;
type StateListener = (state: SocketState) => void;

const PING_INTERVAL_MS = 25000;
const MAX_RETRY_DELAY_MS = 15000;
const RENEW_BEFORE_EXPIRY_MS = 30000;

class ChatSocket {
	private socket: WebSocket | null = null;
	private running = false;
	private retry = 0;
	private pingTimer: ReturnType<typeof setInterval> | null = null;
	private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
	private renewTimer: ReturnType<typeof setTimeout> | null = null;
	private readonly rooms = new Set<string>();
	private readonly frameListeners = new Set<FrameListener>();
	private readonly stateListeners = new Set<StateListener>();
	private state: SocketState = {status: 'idle', nodeId: null};

	start(): void {
		if (this.running) return;
		this.running = true;
		void this.connect();
	}

	stop(): void {
		this.running = false;
		this.rooms.clear();
		this.clearTimers();
		const socket = this.socket;
		this.socket = null;
		socket?.close();
		this.setState({status: 'idle', nodeId: null});
	}

	getState(): SocketState {
		return this.state;
	}

	subscribe(roomId: string): void {
		this.rooms.add(roomId);
		this.write({type: 'SUBSCRIBE', roomId});
	}

	unsubscribe(roomId: string): void {
		this.rooms.delete(roomId);
		this.write({type: 'UNSUBSCRIBE', roomId});
	}

	send(roomId: string, content: string, clientId: string): boolean {
		return this.write({type: 'SEND', roomId, content, clientId});
	}

	typing(roomId: string): boolean {
		return this.write({type: 'TYPING', roomId});
	}

	markRead(roomId: string, messageId: string): boolean {
		return this.write({type: 'READ', roomId, messageId});
	}

	onFrame(listener: FrameListener): () => void {
		this.frameListeners.add(listener);
		return () => {
			this.frameListeners.delete(listener);
		};
	}

	onState(listener: StateListener): () => void {
		this.stateListeners.add(listener);
		listener(this.state);
		return () => {
			this.stateListeners.delete(listener);
		};
	}

	private write(frame: ClientFrame): boolean {
		if (this.state.status !== 'open' || this.socket?.readyState !== WebSocket.OPEN) return false;
		this.socket.send(JSON.stringify(frame));
		return true;
	}

	private async connect(): Promise<void> {
		this.setState({status: 'connecting', nodeId: null});
		let ticket: string;
		try {
			ticket = (await httpClient.post<{ticket: string}>('/ws-ticket')).ticket;
		} catch {
			this.scheduleReconnect();
			return;
		}
		if (!this.running) return;
		const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
		const socket = new WebSocket(`${protocol}://${window.location.host}${env.apiBaseUrl}/ws?ticket=${encodeURIComponent(ticket)}`);
		this.socket = socket;
		socket.addEventListener('message', (event) => this.handleMessage(socket, event));
		socket.addEventListener('close', () => this.handleClose(socket));
	}

	private handleMessage(socket: WebSocket, event: MessageEvent): void {
		if (this.socket !== socket) return;
		let frame: ServerFrame;
		try {
			frame = JSON.parse(event.data as string) as ServerFrame;
		} catch {
			return;
		}
		if (frame.type === 'WELCOME') {
			this.retry = 0;
			this.setState({status: 'open', nodeId: frame.nodeId});
			for (const roomId of this.rooms) socket.send(JSON.stringify({type: 'SUBSCRIBE', roomId}));
			this.pingTimer = setInterval(() => this.write({type: 'PING'}), PING_INTERVAL_MS);
		}
		if (frame.type === 'WELCOME' || frame.type === 'AUTHED') this.scheduleRenew(socket, frame.expiresInSeconds);
		for (const listener of [...this.frameListeners]) listener(frame);
	}

	private handleClose(socket: WebSocket): void {
		if (this.socket !== socket) return;
		this.socket = null;
		this.clearTimers();
		if (this.running) this.scheduleReconnect();
	}

	private scheduleReconnect(): void {
		if (!this.running) return;
		this.setState({status: 'connecting', nodeId: null});
		const delay = Math.min(MAX_RETRY_DELAY_MS, 500 * 2 ** this.retry) + Math.random() * 500;
		this.retry++;
		this.reconnectTimer = setTimeout(() => {
			this.reconnectTimer = null;
			void this.connect();
		}, delay);
	}

	private scheduleRenew(socket: WebSocket, expiresInSeconds: number): void {
		if (this.renewTimer) clearTimeout(this.renewTimer);
		const delay = Math.max(0, expiresInSeconds * 1000 - RENEW_BEFORE_EXPIRY_MS);
		this.renewTimer = setTimeout(() => {
			this.renewTimer = null;
			void this.renew(socket);
		}, delay);
	}

	private async renew(socket: WebSocket): Promise<void> {
		const accessToken = await refreshAccessToken();
		if (!accessToken || this.socket !== socket) return;
		this.write({type: 'AUTH', accessToken});
	}

	private clearTimers(): void {
		if (this.pingTimer) clearInterval(this.pingTimer);
		if (this.reconnectTimer) clearTimeout(this.reconnectTimer);
		if (this.renewTimer) clearTimeout(this.renewTimer);
		this.pingTimer = null;
		this.reconnectTimer = null;
		this.renewTimer = null;
	}

	private setState(state: SocketState): void {
		this.state = state;
		for (const listener of [...this.stateListeners]) listener(state);
	}
}

export const chatSocket = new ChatSocket();
