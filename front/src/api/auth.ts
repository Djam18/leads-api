import type { Credentials, SessionUser } from '@/features/auth/authTypes';
import { apiJson, apiRequest, apiWrite } from './http';

export { AuthError } from './http';

export const auth = {
  login: async (credentials: Credentials): Promise<SessionUser> => apiJson(apiWrite('auth/login', 'POST', credentials)),
  session: async (signal: AbortSignal): Promise<SessionUser> => apiJson(apiRequest('auth/session', { signal })),
  logout: (): Promise<Response> => apiWrite('auth/logout', 'POST'),
  completeLink: (action: 'activate' | 'reset-password', token: string, password: string) =>
    apiWrite(`auth/${action}`, 'POST', { token, password }),
};
