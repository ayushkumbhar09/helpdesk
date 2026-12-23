import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { api, setSessionExpiredHandler, tokenStore } from './api.js';

function answer(status, body) {
  return { ok: status < 400, status, text: async () => (body === undefined ? '' : JSON.stringify(body)) };
}

describe('api', () => {
  beforeEach(() => {
    const values = new Map();
    vi.stubGlobal('sessionStorage', {
      getItem: (key) => values.get(key) ?? null,
      setItem: (key, value) => values.set(key, value),
      removeItem: (key) => values.delete(key),
    });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    setSessionExpiredHandler(() => {});
  });

  it('sends the token and leaves out empty filters', async () => {
    const fetch = vi.fn(async () => answer(200, { items: [] }));
    vi.stubGlobal('fetch', fetch);
    tokenStore.set('abc');

    await api.tickets({ status: 'OPEN', priority: '', page: 0 });

    const [url, options] = fetch.mock.calls[0];
    expect(url).toBe('/api/v1/tickets?status=OPEN&page=0');
    expect(options.headers.Authorization).toBe('Bearer abc');
  });

  it('passes on the message and the field errors from the server', async () => {
    vi.stubGlobal('fetch', async () => answer(400, { detail: 'Invalid request content.', errors: { title: 'must not be blank' } }));

    const error = await api.createTicket({}).catch((caught) => caught);

    expect(error.message).toBe('Invalid request content.');
    expect(error.fields.title).toBe('must not be blank');
  });

  it('ends the session when the token has expired', async () => {
    const expired = vi.fn();
    setSessionExpiredHandler(expired);
    tokenStore.set('old');
    vi.stubGlobal('fetch', async () => answer(401));

    const error = await api.me().catch((caught) => caught);

    expect(error.status).toBe(401);
    expect(expired.mock.calls.length).toBe(1);
  });

  it('does not treat a wrong password as an expired session', async () => {
    const expired = vi.fn();
    setSessionExpiredHandler(expired);
    vi.stubGlobal('fetch', async () => answer(401, { detail: 'Email or password is incorrect' }));

    const error = await api.login({}).catch((caught) => caught);

    expect(error.message).toBe('Email or password is incorrect');
    expect(expired.mock.calls.length).toBe(0);
  });

  it('explains a connection problem', async () => {
    vi.stubGlobal('fetch', async () => {
      throw new TypeError('Failed to fetch');
    });

    const error = await api.categories().catch((caught) => caught);

    expect(error.message).toContain('cannot be reached');
  });

  it('accepts an answer without a body', async () => {
    vi.stubGlobal('fetch', async () => answer(204));

    expect(await api.rejectSuggestion(1)).toBe(null);
  });
});
