/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {useEffect, useState} from 'react';
import {chatSocket, type SocketState} from '@/core/realtime/chatSocket';

export function useSocketState(): SocketState {
	const [state, setState] = useState<SocketState>(chatSocket.getState());
	useEffect(() => chatSocket.onState(setState), []);
	return state;
}
