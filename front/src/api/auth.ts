import type { Credentials, SessionUser } from '../features/auth/authTypes';
import { apiRequest, apiWrite } from './http';

export { AuthError } from './http';

export const auth = {
  login: async (credentials: Credentials): Promise<SessionUser> => (await apiWrite('auth/login', 'POST', credentials)).json(),
  session: async (signal: AbortSignal): Promise<SessionUser> => (await apiRequest('auth/session', { signal })).json(),
  logout: (): Promise<Response> => apiWrite('auth/logout', 'POST'),
  completeLink: (action: 'activate' | 'reset-password', token: string, password: string) =>
    apiWrite(`auth/${action}`, 'POST', { token, password }),
};
