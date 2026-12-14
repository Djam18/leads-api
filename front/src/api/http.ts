export class AuthError extends Error {
  constructor(readonly status: number, message: string, readonly code?: string, readonly matches?: { id: string; fullName: string }[]) {
    super(message);
  }
}

function isJson(response: Response) {
  const type = response.headers.get('Content-Type')?.split(';', 1)[0].trim().toLowerCase();
  return type === 'application/json' || Boolean(type?.startsWith('application/') && type.endsWith('+json'));
}

export async function apiRequest(path: string, init?: RequestInit) {
  const headers = new Headers(init?.headers);
  headers.set('Accept', 'application/json');
  let response: Response;
  try {
    response = await fetch(`/api/v1/${path}`, { credentials: 'same-origin', ...init, headers });
  } catch (error) {
    if (init?.signal?.aborted) throw error;
    throw new AuthError(0, 'Le portail est indisponible. Réessayez dans un instant.');
  }

  if (!response.ok) {
    const error: { code?: string; message?: string; matches?: { id: string; fullName: string }[] } | null =
      isJson(response) ? await response.json().catch(() => null) : null;
    throw new AuthError(response.status, error?.message ?? 'Le service est indisponible. Réessayez dans un instant.', error?.code, error?.matches);
  }
  if (response.status !== 204 && !isJson(response)) {
    throw new AuthError(response.status,
      'Le serveur a renvoyé un format inattendu. Vérifiez que le portail est relié à l’API.', 'API_UNEXPECTED_RESPONSE');
  }
  return response;
}

export async function apiJson<T>(request: Promise<Response>): Promise<T> {
  const response = await request;
  try {
    return await response.json();
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new AuthError(response.status, 'La réponse de l’API est illisible. Réessayez dans un instant.', 'API_INVALID_JSON');
  }
}

export async function apiWrite(path: string, method: 'POST' | 'PATCH' | 'DELETE', body?: object) {
  const csrf = await apiJson<{ headerName: string; token: string }>(apiRequest('auth/csrf'));
  const headers = new Headers({ [csrf.headerName]: csrf.token });
  if (body) headers.set('Content-Type', 'application/json');
  return apiRequest(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
}
