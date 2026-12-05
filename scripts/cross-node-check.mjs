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

function connect(base, ticket) {
	return new Promise((resolve, reject) => {
		const socket = new WebSocket(`${base.replace(/^http/, 'ws')}/api/ws?ticket=${encodeURIComponent(ticket)}`);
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
		const client = {
			socket,
			send: (frame) => socket.send(JSON.stringify(frame)),
			waitFor: (match, timeoutMs = 5000) => new Promise((done, fail) => {
				const existing = frames.find(match);
				if (existing) return done(existing);
				const timer = setTimeout(() => fail(new Error('timed out waiting for frame')), timeoutMs);
				waiters.push({match, resolve: (frame) => { clearTimeout(timer); done(frame); }});
			}),
		};
		client.waitFor((frame) => frame.type === 'WELCOME').then((welcome) => resolve({...client, nodeId: welcome.nodeId}), reject);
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
	check(joined.status === 200 && joined.body?.id === roomId, `bob joins with the invite code on ${joined.node}`);

	const stranger = await signUp(nodeB, `eve_${suffix}`);
	const forbidden = await call(nodeC, `/rooms/${roomId}/messages`, {token: stranger.token});
	check(forbidden.status === 404, `a non-member cannot read the room (${forbidden.status})`);

	const aliceTicket = await call(nodeA, '/ws-ticket', {method: 'POST', token: alice.token});
	const bobTicket = await call(nodeC, '/ws-ticket', {method: 'POST', token: bob.token});
	const aliceSocket = await connect(nodeB, aliceTicket.body.ticket);
	const bobSocket = await connect(nodeC, bobTicket.body.ticket);
	check(aliceSocket.nodeId !== bobSocket.nodeId,
			`alice's socket is on ${aliceSocket.nodeId}, bob's socket is on ${bobSocket.nodeId}`);

	const reused = await connect(nodeA, aliceTicket.body.ticket).then(() => false, () => true);
	check(reused, 'a websocket ticket cannot be reused');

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

	const history = await call(nodeA, `/rooms/${roomId}/messages`, {token: alice.token});
	check(history.body?.messages?.length === 2, `history on ${history.node} has both messages`);

	const refreshed = await call(nodeC, '/auth/refresh', {method: 'POST', cookie: alice.cookie});
	check(refreshed.status === 200 && !!refreshed.body?.accessToken,
			`alice refreshes her token on ${refreshed.node} (logged in on a different node)`);

	await call(nodeB, '/auth/logout', {method: 'POST', cookie: alice.cookie});
	const afterLogout = await call(nodeA, '/auth/refresh', {method: 'POST', cookie: alice.cookie});
	check(afterLogout.status === 401, `the refresh token is revoked everywhere after logout (${afterLogout.status})`);

	aliceSocket.socket.close();
	bobSocket.socket.close();
	console.log(failures === 0 ? '\nall checks passed' : `\n${failures} check(s) failed`);
	process.exit(failures === 0 ? 0 : 1);
}

main().catch((error) => {
	console.error(error);
	process.exit(1);
});
