import type { Credentials, SessionUser } from '../features/auth/authTypes';

export class AuthError extends Error {
  constructor(readonly status: number, message: string, readonly code?: string) {
    super(message);
  }
}

async function request(path: string, init?: RequestInit) {
  let response: Response;
  try {
    response = await fetch(`/api/v1/auth/${path}`, { credentials: 'same-origin', ...init });
  } catch {
    throw new AuthError(0, 'Connexion indisponible. Réessayez dans un instant.');
  }

  if (!response.ok) {
    const error: { code?: string; message?: string } | null = await response.json().catch(() => null);
    throw new AuthError(response.status, error?.message ?? 'Le service est indisponible. Réessayez dans un instant.', error?.code);
  }
  return response;
}

async function post(action: 'login' | 'logout', body?: Credentials) {
  const csrf: { headerName: string; token: string } = await (await request('csrf')).json();
  const headers = new Headers({ [csrf.headerName]: csrf.token });
  if (body) headers.set('Content-Type', 'application/json');
  return request(action, { method: 'POST', headers, body: body ? JSON.stringify(body) : undefined });
}

export const auth = {
  login: async (credentials: Credentials): Promise<SessionUser> => (await post('login', credentials)).json(),
  session: async (): Promise<SessionUser> => (await request('session')).json(),
  logout: (): Promise<Response> => post('logout'),
};
