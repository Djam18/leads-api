import type { AuthSession, Credentials } from '../features/auth/authTypes';

export class AuthError extends Error {
  constructor(readonly status: number, message: string) {
    super(message);
  }
}

async function post(action: string, body?: Credentials, accessToken?: string) {
  const headers = new Headers({ 'X-ACC-Client': '1' });
  if (body) headers.set('Content-Type', 'application/json');
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`);

  let response: Response;
  try {
    response = await fetch(`/api/v1/auth/${action}`, {
      method: 'POST',
      credentials: 'same-origin',
      headers,
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new AuthError(0, 'Connexion indisponible. Réessayez dans un instant.');
  }

  if (!response.ok) {
    const error: { message?: string } | null = await response.json().catch(() => null);
    throw new AuthError(response.status, error?.message ?? 'Le service est indisponible. Réessayez dans un instant.');
  }
  return response;
}

async function withSessionCookie<T>(action: () => Promise<T>): Promise<T> {
  return navigator.locks ? await navigator.locks.request('acc-session-cookie', action) : action();
}

export const auth = {
  login: (credentials: Credentials): Promise<AuthSession> =>
    withSessionCookie(async () => (await post('login', credentials)).json()),
  refresh: (): Promise<AuthSession> =>
    withSessionCookie(async () => (await post('refresh')).json()),
  logout: (accessToken: string): Promise<Response> =>
    withSessionCookie(() => post('logout', undefined, accessToken)),
};
