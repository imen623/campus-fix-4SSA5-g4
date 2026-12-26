import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { getAccessToken } from './auth';

vi.mock('./auth', () => ({ getAccessToken: vi.fn() }));

describe('secured Gateway API client', () => {
  const token = vi.mocked(getAccessToken);
  const fetchMock = vi.fn<typeof fetch>();
  let client: typeof import('./api');

  beforeAll(async () => {
    vi.stubEnv('VITE_API_BASE_URL', '/backend');
    vi.resetModules();
    client = await import('./api');
  });

  beforeEach(() => {
    token.mockReset().mockResolvedValue('session-access-token');
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  afterAll(() => {
    vi.unstubAllEnvs();
  });

  it('attaches the current session JWT and replaces any stale caller token', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ id: 42 }), { status: 200 }));

    await expect(client.apiRequest('/user/users/me', {
      headers: { Authorization: 'Bearer stale-token' },
    })).resolves.toEqual({ id: 42 });

    expect(token).toHaveBeenCalledOnce();
    expect(fetchMock).toHaveBeenCalledOnce();
    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/backend/user/users/me');
    expect(new Headers(options?.headers).get('Authorization')).toBe('Bearer session-access-token');
    expect(options?.credentials).toBe('same-origin');
  });

  it('serializes a POST body as JSON and sends its content type', async () => {
    const body = {
      prenom: 'Amira',
      nom: 'Ben Ali',
      username: 'amira',
      email: 'amira@example.test',
      role: 'TECHNICIEN',
      statut: 'ACTIF',
      keycloakId: 'keycloak-subject',
      profil: null,
    };
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ id: 42, ...body }), { status: 201 }));

    const result = await client.apiRequest<{ id: number }>('/user/users', { method: 'POST', body });

    expect(result.id).toBe(42);
    const [, options] = fetchMock.mock.calls[0];
    expect(options?.method).toBe('POST');
    expect(options?.body).toBe(JSON.stringify(body));
    expect(new Headers(options?.headers).get('Content-Type')).toBe('application/json');
  });

  it('passes FormData unchanged so the browser can supply the multipart boundary', async () => {
    const body = new FormData();
    body.append('file', new Blob(['date,evenementId'], { type: 'text/csv' }), 'journee.csv');
    body.append('date', '2026-12-20');
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ id: '2026-12-20' }), { status: 200 }));

    await client.apiRequest('/greencampus/api/bilans-journaliers/import', { method: 'POST', body });

    const [, options] = fetchMock.mock.calls[0];
    expect(options?.body).toBe(body);
    expect(new Headers(options?.headers).has('Content-Type')).toBe(false);
    expect(new Headers(options?.headers).get('Authorization')).toBe('Bearer session-access-token');
  });

  it('accepts a successful DELETE with an empty 204 response', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await expect(client.apiRequest<void>('/user/users/42', { method: 'DELETE' })).resolves.toBeUndefined();

    expect(fetchMock.mock.calls[0][1]?.method).toBe('DELETE');
  });

  it('rejects a backend 503 as ApiError with the server message and never reports success', async () => {
    const problem = {
      message: 'Service Intervention temporairement indisponible',
      service: 'intervention',
      degraded: true,
    };
    fetchMock.mockResolvedValue(new Response(JSON.stringify(problem), {
      status: 503,
      headers: { 'Content-Type': 'application/json' },
    }));

    const request = client.apiRequest('/intervention/api/interventions', {
      method: 'POST',
      body: { description: 'Intervention de contrôle' },
    });

    await expect(request).rejects.toBeInstanceOf(client.ApiError);
    await expect(request).rejects.toMatchObject({
      status: 503,
      message: problem.message,
      details: problem,
    });
    expect(fetchMock).toHaveBeenCalledOnce();
  });

  it.each(['https://external.example/user/users', '//external.example/user/users'])(
    'rejects an external URL before requesting a token or sending a fetch: %s',
    async (path) => {
      await expect(client.apiRequest(path)).rejects.toThrow('Chemin de service non autorisé.');
      expect(token).not.toHaveBeenCalled();
      expect(fetchMock).not.toHaveBeenCalled();
    },
  );

  it('routes training-workshop API calls through the Gateway prefix with the session JWT', async () => {
    const page = { content: [{ id: 1, titre: 'Spring Cloud' }], totalElements: 1, totalPages: 1, number: 0, size: 10 };
    fetchMock.mockResolvedValue(new Response(JSON.stringify(page), { status: 200 }));

    await expect(client.apiRequest('/training-workshop/api/formations?page=0&size=10')).resolves.toEqual(page);

    expect(token).toHaveBeenCalledOnce();
    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/backend/training-workshop/api/formations?page=0&size=10');
    expect(new Headers(options?.headers).get('Authorization')).toBe('Bearer session-access-token');
    expect(options?.credentials).toBe('same-origin');
  });

  it('sends no request when the session cannot supply a valid token', async () => {
    const expiredSession = new Error('Votre session a expiré. Reconnectez-vous.');
    token.mockRejectedValueOnce(expiredSession);

    await expect(client.apiRequest('/user/users/me')).rejects.toBe(expiredSession);
    expect(token).toHaveBeenCalledOnce();
    expect(fetchMock).not.toHaveBeenCalled();
  });
});