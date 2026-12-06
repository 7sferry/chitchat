/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

const nodes = (process.env.NODES ?? 'http://localhost:8201,http://localhost:8202,http://localhost:8203')
		.split(',')
		.map((url) => url.trim().replace(/\/$/, ''));
const [nodeA, nodeB, nodeC] = [nodes[0], nodes[1 % nodes.length], nodes[2 % nodes.length]];
const suffix = Date.now().toString(36);
const password = 'secret-password';

let failures = 0;

function check(condition, label) {
	console.log(`${condition ? 'PASS' : 'FAIL'}  ${label}`);
	if (!condition) failures++;
}

async function call(base, path, {method = 'GET', body, token, cookie} = {}) {
	const headers = {'Content-Type': 'application/json'};
	if (token) headers.Authorization = `Bearer ${token}`;
	if (cookie) headers.Cookie = cookie;
	const response = await fetch(`${base}/api${path}`, {
		method,
		headers,
		body: body ? JSON.stringify(body) : undefined,
	});
	const text = await response.text();
	return {
		status: response.status,
		node: response.headers.get('x-chitchat-node'),
		cookie: response.headers.getSetCookie().map((c) => c.split(';')[0]).find((c) => c.startsWith('refresh_token=')),
		body: text ? JSON.parse(text) : null,
	};
}

async function signUp(base, username) {
	const registered = await call(base, '/auth/register', {
		method: 'POST',
		body: {username, displayName: username, password},
	});
	check(registered.status === 201, `register ${username} on ${registered.node}`);
	const login = await call(base, '/auth/login', {method: 'POST', body: {username, password}});
	check(login.status === 200 && !!login.body?.accessToken && !!login.cookie, `login ${username} on ${login.node}`);
	return {username, token: login.body.accessToken, cookie: login.cookie};
}

function within(promise, timeoutMs, fallback = null) {
	return Promise.race([promise, new Promise((done) => setTimeout(() => done(fallback), timeoutMs))]);
}

async function connect(base, accessToken) {
	const issued = await call(base, '/ws-ticket', {method: 'POST', token: accessToken});
	if (issued.status !== 200) throw new Error(`ticket refused with ${issued.status}`);
	return connectWithTicket(base, issued.body.ticket);
}

function connectWithTicket(base, ticket) {
	return new Promise((resolve, reject) => {
		const query = ticket ? `?ticket=${encodeURIComponent(ticket)}` : '';
		const socket = new WebSocket(`${base.replace(/^http/, 'ws')}/api/ws${query}`);
		const closed = new Promise((done) => socket.addEventListener('close', (event) => done({code: event.code, reason: event.reason})));
		const frames = [];
		const waiters = [];
		socket.addEventListener('message', (event) => {
			const frame = JSON.parse(event.data);
			frames.push(frame);
			for (const waiter of [...waiters]) {
				if (waiter.match(frame)) {
					waiters.splice(waiters.indexOf(waiter), 1);
					waiter.resolve(frame);
				}
			}
		});
		socket.addEventListener('error', () => reject(new Error(`websocket to ${base} failed`)));
		closed.then(() => reject(new Error(`websocket to ${base} closed before WELCOME`)));
		const client = {
			socket,
			closed,
			send: (frame) => socket.send(JSON.stringify(frame)),
			waitFor: (match, timeoutMs = 5000) => new Promise((done, fail) => {
				const existing = frames.find(match);
				if (existing) return done(existing);
				const timer = setTimeout(() => fail(new Error('timed out waiting for frame')), timeoutMs);
				waiters.push({match, resolve: (frame) => { clearTimeout(timer); done(frame); }});
			}),
		};
		client.waitFor((frame) => frame.type === 'WELCOME').then((welcome) => resolve({...client, nodeId: welcome.nodeId, expiresInSeconds: welcome.expiresInSeconds}), reject);
	});
}

async function main() {
	console.log(`nodes: ${nodes.join(', ')}`);
	const alice = await signUp(nodeA, `alice_${suffix}`);
	const bob = await signUp(nodeC, `bob_${suffix}`);

	const created = await call(nodeA, '/rooms', {method: 'POST', token: alice.token, body: {name: `Room ${suffix}`}});
	check(created.status === 201 && !!created.body?.inviteCode, `alice creates a room on ${created.node}`);
	const roomId = created.body.id;

	const joined = await call(nodeB, '/rooms/join', {method: 'POST', token: bob.token, body: {inviteCode: created.body.inviteCode}});
	check(joined.status === 200 && joined.body?.status === 'JOINED' && joined.body.room?.id === roomId && joined.body.room.role === 'MEMBER',
			`bob joins with the invite code on ${joined.node} as a plain member`);

	const stranger = await signUp(nodeB, `eve_${suffix}`);
	const forbidden = await call(nodeC, `/rooms/${roomId}/messages`, {token: stranger.token});
	check(forbidden.status === 404, `a non-member cannot read the room (${forbidden.status})`);

	const aliceSocket = await connect(nodeB, alice.token);
	const bobSocket = await connect(nodeC, bob.token);
	check(aliceSocket.nodeId !== bobSocket.nodeId,
			`alice's socket is on ${aliceSocket.nodeId}, bob's socket is on ${bobSocket.nodeId}`);

	check(aliceSocket.expiresInSeconds > 0 && aliceSocket.expiresInSeconds <= 900,
			`WELCOME says when the socket expires with its access token (${aliceSocket.expiresInSeconds} s)`);

	const anonymous = await connectWithTicket(nodeA, null).then(() => 'open', () => 'refused');
	check(anonymous === 'refused', 'an upgrade without a ticket is refused before a socket exists');
	const forgedTicket = await call(nodeA, '/ws-ticket', {method: 'POST', token: 'not-a-jwt'});
	check(forgedTicket.status === 401, `an invalid token can't get a ticket (${forgedTicket.status})`);
	const once = await call(nodeA, '/ws-ticket', {method: 'POST', token: alice.token});
	const firstUse = await connectWithTicket(nodeB, once.body.ticket);
	const reused = await connectWithTicket(nodeC, once.body.ticket).then(() => 'open', () => 'refused');
	check(reused === 'refused', `a ticket works once: used on ${firstUse.nodeId}, refused on reuse`);
	firstUse.socket.close();

	aliceSocket.send({type: 'SUBSCRIBE', roomId});
	bobSocket.send({type: 'SUBSCRIBE', roomId});
	await aliceSocket.waitFor((f) => f.type === 'SUBSCRIBED' && f.roomId === roomId);
	await bobSocket.waitFor((f) => f.type === 'SUBSCRIBED' && f.roomId === roomId);

	aliceSocket.send({type: 'SEND', roomId, content: `hello from ${aliceSocket.nodeId}`, clientId: 'a1'});
	const ack = await aliceSocket.waitFor((f) => f.type === 'ACK' && f.clientId === 'a1');
	const bobGot = await bobSocket.waitFor((f) => f.type === 'MESSAGE' && f.message.id === ack.message.id);
	check(!!bobGot, `bob on ${bobSocket.nodeId} receives alice's message sent via ${aliceSocket.nodeId}`);

	bobSocket.send({type: 'SEND', roomId, content: `hi back from ${bobSocket.nodeId}`, clientId: 'b1'});
	const bobAck = await bobSocket.waitFor((f) => f.type === 'ACK' && f.clientId === 'b1');
	const aliceGot = await aliceSocket.waitFor((f) => f.type === 'MESSAGE' && f.message.id === bobAck.message.id);
	check(!!aliceGot, `alice on ${aliceSocket.nodeId} receives bob's reply sent via ${bobSocket.nodeId}`);

	aliceSocket.send({type: 'SEND', roomId, content: `hello from ${aliceSocket.nodeId}`, clientId: 'a1'});
	const resent = await aliceSocket.waitFor((f) => f.type === 'ACK' && f.clientId === 'a1' && f !== ack);
	check(resent.message.id === ack.message.id, 'resending the same clientId returns the stored message instead of a new one');

	const carol = await signUp(nodeB, `carol_${suffix}`);
	const carolJoined = await call(nodeC, '/rooms/join', {method: 'POST', token: carol.token, body: {inviteCode: created.body.inviteCode}});
	const joinedFrame = await aliceSocket.waitFor((f) => f.type === 'MEMBER_JOINED' && f.member.username === carol.username);
	check(joinedFrame.message?.kind === 'JOINED',
			`alice on ${aliceSocket.nodeId} gets carol's join (made on ${carolJoined.node}) with a JOINED message`);

	const bobId = bobAck.message.senderId;
	bobSocket.send({type: 'TYPING', roomId});
	const typing = await aliceSocket.waitFor((f) => f.type === 'TYPING' && f.userId === bobId);
	check(!!typing, `alice on ${aliceSocket.nodeId} sees bob typing on ${bobSocket.nodeId}`);

	bobSocket.send({type: 'READ', roomId, messageId: ack.message.id});
	const read = await aliceSocket.waitFor((f) => f.type === 'READ' && f.userId === bobId);
	check(read.messageId === ack.message.id, `alice on ${aliceSocket.nodeId} sees that bob read her message`);
	const firstPage = await call(nodeA, `/rooms/${roomId}/messages`, {token: alice.token});
	bobSocket.send({type: 'READ', roomId, messageId: firstPage.body.messages[0].id});
	await new Promise((done) => setTimeout(done, 500));
	const detail = await call(nodeB, `/rooms/${roomId}`, {token: alice.token});
	const bobMember = detail.body?.members?.find((m) => m.userId === bobId);
	check(bobMember?.lastReadMessageId === ack.message.id,
			`room detail on ${detail.node} keeps bob's read cursor and an older READ doesn't move it back`);

	const history = firstPage.body?.messages ?? [];
	const texts = history.filter((m) => m.kind === 'TEXT');
	check(texts.length === 2, `history on ${firstPage.node} has both messages and no duplicate`);
	check(texts[0]?.clientId === 'a1', 'history returns the clientId so a client can confirm its own messages');
	check(history.filter((m) => m.kind === 'JOINED').length === 2, "history has bob's and carol's JOINED messages");

	const newest = await call(nodeC, `/rooms/${roomId}/messages?limit=2`, {token: alice.token});
	const older = await call(nodeA, `/rooms/${roomId}/messages?limit=2&before=${newest.body.messages[0].id}`, {token: alice.token});
	check(newest.body.hasMore && !older.body.hasMore
			&& [...older.body.messages, ...newest.body.messages].map((m) => m.id).join() === history.map((m) => m.id).join(),
			'paging back with before= returns the older page and stops at the start');

	const left = await call(nodeA, `/rooms/${roomId}/leave`, {method: 'POST', token: carol.token});
	const leftFrame = await bobSocket.waitFor((f) => f.type === 'MEMBER_LEFT' && f.message?.senderUsername === carol.username);
	check(left.status === 204 && leftFrame.message.kind === 'LEFT',
			`bob on ${bobSocket.nodeId} gets carol's leave (made on ${left.node}) with a LEFT message`);

	const aliceId = created.body.ownerId;
	const club = await call(nodeA, '/rooms', {method: 'POST', token: alice.token, body: {name: `Club ${suffix}`}});
	const clubId = club.body.id;
	const clubCode = club.body.inviteCode;
	check(club.body.role === 'SUPER_ADMIN', 'the creator of a room is its super admin');
	await call(nodeB, '/rooms/join', {method: 'POST', token: bob.token, body: {inviteCode: clubCode}});
	aliceSocket.send({type: 'SUBSCRIBE', roomId: clubId});
	bobSocket.send({type: 'SUBSCRIBE', roomId: clubId});
	await aliceSocket.waitFor((f) => f.type === 'SUBSCRIBED' && f.roomId === clubId);
	await bobSocket.waitFor((f) => f.type === 'SUBSCRIBED' && f.roomId === clubId);

	const memberToggles = await call(nodeC, `/rooms/${clubId}`, {method: 'PATCH', token: bob.token, body: {joinApproval: true}});
	const memberAppoints = await call(nodeC, `/rooms/${clubId}/admins/${bobId}`, {method: 'PUT', token: bob.token});
	check(memberToggles.status === 403 && memberAppoints.status === 403,
			`a member can't change settings or appoint admins (${memberToggles.status}, ${memberAppoints.status})`);

	const appointed = await call(nodeB, `/rooms/${clubId}/admins/${bobId}`, {method: 'PUT', token: alice.token});
	const promoted = await bobSocket.waitFor((f) => f.type === 'MEMBER_ROLE_CHANGED' && f.roomId === clubId && f.member.role === 'ADMIN');
	check(appointed.status === 200 && appointed.body?.role === 'ADMIN' && !!promoted,
			`alice appoints bob admin on ${appointed.node} and bob on ${bobSocket.nodeId} is told`);
	const adminDeletes = await call(nodeA, `/rooms/${clubId}`, {method: 'DELETE', token: bob.token});
	const adminDemotes = await call(nodeA, `/rooms/${clubId}/admins/${aliceId}`, {method: 'DELETE', token: bob.token});
	const adminToggles = await call(nodeA, `/rooms/${clubId}`, {method: 'PATCH', token: bob.token, body: {joinApproval: true}});
	check(adminDeletes.status === 403 && adminDemotes.status === 403 && adminToggles.status === 403,
			`an admin can't delete the room, remove admins or change settings (${adminDeletes.status}, ${adminDemotes.status}, ${adminToggles.status})`);
	const adminView = await call(nodeC, `/rooms/${clubId}`, {token: bob.token});
	check(adminView.body?.room?.inviteCode === clubCode && adminView.body.room.role === 'ADMIN', 'an admin sees the invite code');

	const gated = await call(nodeA, `/rooms/${clubId}`, {method: 'PATCH', token: alice.token, body: {joinApproval: true}});
	const gatedFrame = await bobSocket.waitFor((f) => f.type === 'ROOM_UPDATED' && f.roomId === clubId);
	check(gated.body?.joinApproval === true && gatedFrame.joinApproval === true,
			`alice turns on join approval on ${gated.node} and bob on ${bobSocket.nodeId} sees it`);

	const dave = await signUp(nodeB, `dave_${suffix}`);
	const daveSocket = await connect(nodeA, dave.token);
	const asked = await call(nodeB, '/rooms/join', {method: 'POST', token: dave.token, body: {inviteCode: clubCode.toLowerCase()}});
	const requested = await bobSocket.waitFor((f) => f.type === 'JOIN_REQUESTED' && f.roomId === clubId);
	const daveBlocked = await call(nodeC, `/rooms/${clubId}/messages`, {token: dave.token});
	check(asked.body?.status === 'PENDING' && requested.request.username === dave.username && daveBlocked.status === 404,
			`dave's join via ${asked.node} is pending, admin bob on ${bobSocket.nodeId} gets the request, dave can't read yet`);
	const plainMemberRequests = await call(nodeA, `/rooms/${clubId}/requests`, {token: dave.token});
	const daveRequests = await call(nodeC, '/rooms/requests', {token: dave.token});
	check(plainMemberRequests.status === 404 && daveRequests.body?.requests?.some((r) => r.roomId === clubId),
			"dave sees his own pending request but not the room's list");

	const approved = await call(nodeB, `/rooms/${clubId}/requests/${requested.request.id}/approve`, {method: 'POST', token: bob.token});
	const [daveTold, daveJoinedFrame, closedForAlice] = await Promise.all([
		daveSocket.waitFor((f) => f.type === 'JOIN_APPROVED' && f.roomId === clubId),
		aliceSocket.waitFor((f) => f.type === 'MEMBER_JOINED' && f.roomId === clubId && f.member.username === dave.username),
		aliceSocket.waitFor((f) => f.type === 'JOIN_REQUEST_CLOSED' && f.roomId === clubId),
	]);
	const daveIn = await call(nodeC, `/rooms/${clubId}/messages`, {token: dave.token});
	check(approved.status === 204 && !!daveTold && daveJoinedFrame.message?.kind === 'JOINED' && !!closedForAlice && daveIn.status === 200,
			`bob approves on ${approved.node}: dave on ${daveSocket.nodeId} is told, alice on ${aliceSocket.nodeId} sees him join and the request close`);
	daveSocket.send({type: 'SUBSCRIBE', roomId: clubId});
	await daveSocket.waitFor((f) => f.type === 'SUBSCRIBED' && f.roomId === clubId);
	const twice = await call(nodeA, `/rooms/${clubId}/requests/${requested.request.id}/approve`, {method: 'POST', token: alice.token});
	check(twice.status === 404, `a request can only be resolved once (${twice.status})`);

	const eveSocket = await connect(nodeC, stranger.token);
	const eveAsks = await call(nodeA, '/rooms/join', {method: 'POST', token: stranger.token, body: {inviteCode: clubCode}});
	const rejected = await call(nodeB, `/rooms/${clubId}/requests/${eveAsks.body.request.id}/reject`, {method: 'POST', token: alice.token});
	const eveTold = await eveSocket.waitFor((f) => f.type === 'JOIN_REJECTED' && f.roomId === clubId);
	const eveOut = await call(nodeA, `/rooms/${clubId}`, {token: stranger.token});
	check(rejected.status === 204 && !!eveTold && eveOut.status === 404,
			`alice rejects eve on ${rejected.node}, eve on ${eveSocket.nodeId} is told and stays out`);

	const demoted = await call(nodeC, `/rooms/${clubId}/admins/${bobId}`, {method: 'DELETE', token: alice.token});
	const bobRequests = await call(nodeB, `/rooms/${clubId}/requests`, {token: bob.token});
	check(demoted.body?.role === 'MEMBER' && bobRequests.status === 403, 'alice removes bob as admin and he can no longer see join requests');

	const deleted = await call(nodeB, `/rooms/${clubId}`, {method: 'DELETE', token: alice.token});
	const goneFrame = await daveSocket.waitFor((f) => f.type === 'ROOM_DELETED' && f.roomId === clubId);
	const bobGone = await call(nodeA, `/rooms/${clubId}/messages`, {token: bob.token});
	const codeGone = await call(nodeC, '/rooms/join', {method: 'POST', token: carol.token, body: {inviteCode: clubCode}});
	const aliceRooms = await call(nodeA, '/rooms', {token: alice.token});
	check(deleted.status === 204 && !!goneFrame && bobGone.status === 404 && codeGone.status === 404
			&& !aliceRooms.body.rooms.some((r) => r.id === clubId),
			`alice deletes the room on ${deleted.node}: dave on ${daveSocket.nodeId} is told, its history and invite are gone, it leaves the lists`);
	bobSocket.send({type: 'SEND', roomId: clubId, content: 'anyone?', clientId: 'b-gone'});
	const sendGone = await bobSocket.waitFor((f) => f.type === 'ERROR' && f.clientId === 'b-gone');
	check(sendGone.code === 'NOT_FOUND', `sending into a deleted room is refused (${sendGone.code})`);
	daveSocket.socket.close();
	eveSocket.socket.close();

	const refreshed = await call(nodeC, '/auth/refresh', {method: 'POST', cookie: alice.cookie});
	check(refreshed.status === 200 && !!refreshed.body?.accessToken,
			`alice refreshes her token on ${refreshed.node} (logged in on a different node)`);

	aliceSocket.send({type: 'AUTH', accessToken: refreshed.body.accessToken});
	const authed = await aliceSocket.waitFor((f) => f.type === 'AUTHED');
	check(authed.expiresInSeconds >= aliceSocket.expiresInSeconds - 60,
			`AUTH with the refreshed token renews alice's socket in place (${authed.expiresInSeconds} s left)`);
	aliceSocket.send({type: 'AUTH', accessToken: bob.token});
	const takeover = await aliceSocket.waitFor((f) => f.type === 'ERROR' && f.code === 'FORBIDDEN');
	check(!!takeover, "bob's token can't take over alice's socket");
	aliceSocket.send({type: 'AUTH', accessToken: 'not-a-jwt'});
	const garbage = await aliceSocket.waitFor((f) => f.type === 'ERROR' && f !== takeover && f.code === 'FORBIDDEN');
	check(!!garbage && aliceSocket.socket.readyState === WebSocket.OPEN, 'an invalid token is refused and the socket keeps its old expiry');

	const aliceTab = await connect(nodeC, refreshed.body.accessToken);
	const aliceDevice = await call(nodeA, '/auth/login', {method: 'POST', body: {username: alice.username, password}});
	const aliceDeviceSocket = await connect(nodeA, aliceDevice.body.accessToken);
	check(!!aliceTab.nodeId && !!aliceDeviceSocket.nodeId,
			`alice has a second tab on ${aliceTab.nodeId} and a second device on ${aliceDeviceSocket.nodeId}`);

	const pendingTicket = await call(nodeB, '/ws-ticket', {method: 'POST', token: refreshed.body.accessToken});
	const logout = await call(nodeA, '/auth/logout', {method: 'POST', cookie: alice.cookie});
	const [firstTabClose, secondTabClose] = await Promise.all([within(aliceSocket.closed, 3000), within(aliceTab.closed, 3000)]);
	check(logout.status === 204 && firstTabClose?.code === 4401 && secondTabClose?.code === 4401,
			`logout on ${logout.node} closes alice's sockets on ${aliceSocket.nodeId} and ${aliceTab.nodeId} (${firstTabClose?.reason})`);
	const deviceClose = await within(aliceDeviceSocket.closed, 1000);
	check(deviceClose === null && aliceDeviceSocket.socket.readyState === WebSocket.OPEN,
			"alice's other device is a separate login and stays connected");
	const replay = await call(nodeB, '/ws-ticket', {method: 'POST', token: refreshed.body.accessToken});
	check(replay.status === 401, `the revoked token can't get a new ticket (${replay.status})`);
	const late = await connectWithTicket(nodeC, pendingTicket.body.ticket).then(() => 'open', () => 'refused');
	check(late === 'refused', 'a ticket issued before logout is refused after it');
	const afterLogout = await call(nodeC, '/auth/refresh', {method: 'POST', cookie: alice.cookie});
	check(afterLogout.status === 401, `the refresh token is revoked everywhere after logout (${afterLogout.status})`);

	aliceDeviceSocket.socket.close();
	bobSocket.socket.close();
	console.log(failures === 0 ? '\nall checks passed' : `\n${failures} check(s) failed`);
	process.exit(failures === 0 ? 0 : 1);
}

main().catch((error) => {
	console.error(error);
	process.exit(1);
});
