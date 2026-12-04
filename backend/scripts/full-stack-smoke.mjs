import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { setTimeout as delay } from 'node:timers/promises';

// Opt-in: creates isolated test records in a local stack; never deletes existing data.
assert.equal(process.env.E2E_REAL_BACKEND, 'true', 'Set E2E_REAL_BACKEND=true for the local stack');
const base = 'http://127.0.0.1:8080/api/v1';
const id = randomUUID().replaceAll('-', '').slice(0, 10);
const email = `stack-${id}@example.test`;
const password = 'FullStackTest123!';
let accessToken;
let workspaceId;

async function api(method, path, expectedStatus, body) {
  const headers = {};
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  if (workspaceId) headers['X-Workspace-Id'] = workspaceId;
  if (body && !(body instanceof FormData)) headers['Content-Type'] = 'application/json';
  const response = await fetch(`${base}${path}`, {
    method, headers,
    body: body instanceof FormData ? body : body ? JSON.stringify(body) : undefined,
    signal: AbortSignal.timeout(30000),
  });
  const text = await response.text();
  assert.equal(response.status, expectedStatus, `${method} ${path}: ${text}`);
  console.log(`PASS ${method} ${path} (${response.status})`);
  return text ? JSON.parse(text) : undefined;
}

async function confirmationToken() {
  for (let attempt = 0; attempt < 30; attempt++) {
    const response = await fetch(`http://127.0.0.1:8025/api/v2/search?kind=to&query=${email}`, {
      signal: AbortSignal.timeout(5000),
    });
    assert.equal(response.status, 200);
    const inbox = await response.json();
    for (const message of inbox.items) {
      const body = message.Content.Body.replace(/=\r?\n/g, '').replace(/=3D/g, '=');
      const token = body.match(/token=([A-Za-z0-9_.-]+)/)?.[1];
      if (token) return token;
    }
    await delay(1000);
  }
  throw new Error('Confirmation email did not arrive in MailHog');
}

async function checkCors() {
  for (const [origin, requestedHeaders, expected] of [
    ['http://localhost:4200', 'authorization,content-type,x-workspace-id', 200],
    ['https://untrusted.example', 'authorization', 403],
    ['http://localhost:4200', 'x-user-id', 403],
  ]) {
    const response = await fetch(`${base}/channels`, {
      method: 'OPTIONS',
      headers: { Origin: origin, 'Access-Control-Request-Method': 'POST',
        'Access-Control-Request-Headers': requestedHeaders },
      signal: AbortSignal.timeout(10000),
    });
    assert.equal(response.status, expected, `CORS ${origin} ${requestedHeaders}`);
    if (expected === 200) assert.equal(response.headers.get('access-control-allow-origin'), origin);
    console.log(`PASS CORS ${origin} ${requestedHeaders} (${expected})`);
  }
}

async function checkWebSocket() {
  await new Promise((resolve, reject) => {
    const socket = new WebSocket(`ws://127.0.0.1:8080/ws/messages?token=${accessToken}`);
    const timer = setTimeout(() => finish(new Error('STOMP connection timeout')), 15000);
    function finish(error) {
      clearTimeout(timer);
      socket.close();
      if (error) reject(error); else resolve();
    }
    socket.onopen = () => socket.send(
      `CONNECT\naccept-version:1.2\nhost:localhost\nAuthorization:Bearer ${accessToken}\n\n\0`
    );
    socket.onerror = () => finish(new Error('WebSocket transport failed'));
    socket.onmessage = event => {
      const frame = String(event.data);
      if (frame.startsWith('CONNECTED')) finish();
      if (frame.startsWith('ERROR')) finish(new Error(`STOMP rejected connection: ${frame}`));
    };
  });
  console.log('PASS authenticated WebSocket/STOMP connection');
}

await checkCors();
await api('POST', '/auth/register', 201, { name: 'Stack Audit', username: `stack_${id}`, email, password });
await api('POST', '/auth/verify-email', 200, { token: await confirmationToken() });
const session = await api('POST', '/auth/login', 200, { email, password });
accessToken = session.accessToken;
assert.ok(accessToken);
const profile = await api('GET', '/users/me', 200);
assert.equal(profile.email, email);
const workspace = await api('POST', '/workspaces', 201, { name: `Stack audit ${id}` });
workspaceId = workspace.id;
assert.ok(workspaceId);
await api('GET', '/workspaces', 200);
const channel = await api('POST', '/channels', 201, { name: `audit-${id}`, visibility: 'PUBLIC' });
await api('GET', '/channels', 200);
const messages = `/conversations/${channel.id}/messages`;
const message = await api('POST', messages, 201, { content: 'Stack audit message', messageType: 'TEXT' });
await api('GET', messages, 200);
await api('POST', `${messages}/${message.id}/replies`, 201, { content: 'Stack audit reply', messageType: 'TEXT' });
const replies = await api('GET', `${messages}/${message.id}/replies`, 200);
assert.equal(replies.length, 1);
assert.equal(replies[0].parentId, message.id);
const reloadedMessages = await api('GET', messages, 200);
assert.equal(reloadedMessages.find(item => item.id === message.id).replyCount, 1);
// The API returns replies too; the frontend filters them using parentId.
assert.equal(reloadedMessages.find(item => item.id === replies[0].id).parentId, message.id);
const tasks = `/workspaces/${workspaceId}/tasks`;
const task = await api('POST', tasks, 201, { code: `AUD-${id}`, title: 'Stack audit task',
  priority: 'HIGH', channelId: channel.id, messageId: message.id, assigneeIds: [session.userId] });
await api('PATCH', `${tasks}/${task.id}`, 200, { title: 'Stack audit task updated', status: 'IN_PROGRESS' });
const persistedTask = await api('GET', `${tasks}/${task.id}`, 200);
assert.equal(persistedTask.title, 'Stack audit task updated');
assert.equal(persistedTask.status, 'IN_PROGRESS');
await api('GET', tasks, 200);
const upload = new FormData();
upload.append('file', new Blob(['Stack audit file'], { type: 'text/plain' }), `audit-${id}.txt`);
const file = await api('POST', `/files/upload?workspaceId=${workspaceId}`, 201, upload);
await api('GET', `/files/workspace/${workspaceId}`, 200);
const download = await api('GET', `/files/${file.id}/download-url`, 200);
const downloaded = await fetch(download.url, { signal: AbortSignal.timeout(10000) });
assert.equal(downloaded.status, 200);
assert.equal(await downloaded.text(), 'Stack audit file');
console.log('PASS signed file download from outside Docker');
await api('GET', '/notifications', 200);
await checkWebSocket();
await api('DELETE', `${tasks}/${task.id}`, 204);
await api('GET', `${tasks}/${task.id}`, 404);
console.log(`FULL STACK SMOKE PASSED. Local fixture workspace: ${workspaceId}`);
