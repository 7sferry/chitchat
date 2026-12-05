/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {Navigate, Route, Routes} from 'react-router-dom';
import {RequireAuth} from '@/features/auth/RequireAuth.tsx';
import {LoginPage} from '@/features/auth/LoginPage.tsx';
import {RegisterPage} from '@/features/auth/RegisterPage.tsx';
import {ChatLayout} from '@/features/rooms/ChatLayout.tsx';
import {RoomPage} from '@/features/rooms/RoomPage.tsx';
import {JoinRoomPage} from '@/features/rooms/JoinRoomPage.tsx';
import {EmptyRoomPage} from '@/features/rooms/EmptyRoomPage.tsx';

export default function App() {
	return (
			<Routes>
				<Route path="/login" element={<LoginPage/>}/>
				<Route path="/register" element={<RegisterPage/>}/>
				<Route element={<RequireAuth><ChatLayout/></RequireAuth>}>
					<Route index element={<EmptyRoomPage/>}/>
					<Route path="/rooms/:roomId" element={<RoomPage/>}/>
					<Route path="/join/:code" element={<JoinRoomPage/>}/>
				</Route>
				<Route path="*" element={<Navigate to="/" replace/>}/>
			</Routes>
	);
}
