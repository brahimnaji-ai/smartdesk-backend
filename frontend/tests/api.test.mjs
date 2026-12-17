import test from 'node:test';
import assert from 'node:assert/strict';
import { api, ApiError, clearSecurity } from '../src/api.ts';

globalThis.window = new EventTarget();
function json(body, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

test('writes obtain a CSRF token and send the same-origin session cookie', async () => {
  clearSecurity();
  const calls = [];
  globalThis.fetch = async (url, options) => {
    calls.push({ url, options });
    if (url === '/api/auth/csrf') return json({ headerName: 'X-CSRF-TOKEN', token: 'test-token' });
    return new Response(null, { status: 204 });
  };
  await api.write('POST', '/tickets/1/start');
  await api.write('PUT', '/notifications/2/read');
  assert.equal(calls.length, 3);
  assert.equal(calls[1].options.credentials, 'same-origin');
  assert.equal(calls[1].options.headers['X-CSRF-TOKEN'], 'test-token');
  assert.equal(calls[2].options.method, 'PUT');
});

test('a rejected write reports the failure and obtains a fresh token next time', async () => {
  clearSecurity();
  let tokens = 0;
  let writes = 0;
  globalThis.fetch = async url => {
    if (url === '/api/auth/csrf') return json({ headerName: 'X-CSRF-TOKEN', token: String(++tokens) });
    if (url === '/api/auth/session') return json({ userId: 1 });
    if (++writes === 1) return json({ error: 'Access denied' }, 403);
    return new Response(null, { status: 204 });
  };
  await assert.rejects(api.write('POST', '/tickets/1/start'), e => e instanceof ApiError && e.status === 403);
  assert.equal(writes, 1);
  await api.write('POST', '/tickets/1/start');
  assert.equal(tokens, 2);
});

test('a CSRF rejection with an expired session returns the user to sign-in', async () => {
  clearSecurity();
  let expired = false;
  const listener = () => { expired = true; };
  window.addEventListener('session-expired', listener);
  globalThis.fetch = async url => url === '/api/auth/csrf'
    ? json({ headerName: 'X-CSRF-TOKEN', token: 'test' })
    : json({ error: 'Access denied' }, url === '/api/auth/session' ? 401 : 403);
  await assert.rejects(api.write('POST', '/tickets/1/start'), e => e.status === 403);
  assert.equal(expired, true);
  window.removeEventListener('session-expired', listener);
});

test('expired sessions notify the application while invalid login does not', async () => {
  clearSecurity();
  let expirations = 0;
  const listener = () => { expirations++; };
  window.addEventListener('session-expired', listener);
  globalThis.fetch = async () => json({ error: 'Authentication required' }, 401);
  await assert.rejects(api.get('/tickets'), e => e.status === 401);
  await assert.rejects(api.get('/auth/session', true), e => e.status === 401);
  assert.equal(expirations, 1);
  window.removeEventListener('session-expired', listener);
});
