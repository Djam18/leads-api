export class AuthError extends Error {
  constructor(readonly status: number, message: string, readonly code?: string) {
    super(message);
  }
}

export async function apiRequest(path: string, init?: RequestInit) {
  let response: Response;
  try {
    response = await fetch(`/api/v1/${path}`, { credentials: 'same-origin', ...init });
  } catch (error) {
    if (init?.signal?.aborted) throw error;
    throw new AuthError(0, 'Le portail est indisponible. Réessayez dans un instant.');
  }

  if (!response.ok) {
    const error: { code?: string; message?: string } | null = await response.json().catch(() => null);
    throw new AuthError(response.status, error?.message ?? 'Le service est indisponible. Réessayez dans un instant.', error?.code);
  }
  return response;
}

export async function apiWrite(path: string, method: 'POST' | 'PATCH', body?: object) {
  const csrf: { headerName: string; token: string } = await (await apiRequest('auth/csrf')).json();
  const headers = new Headers({ [csrf.headerName]: csrf.token });
  if (body) headers.set('Content-Type', 'application/json');
  return apiRequest(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
}
