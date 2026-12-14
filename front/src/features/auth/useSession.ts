import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback } from 'react';
import { auth, AuthError } from '@/api/auth';
import { accountsKey, prospectsKey, sessionKey } from '@/api/queryClient';
import type { SessionUser, Credentials } from './authTypes';

type SessionState =
  | { status: 'loading' }
  | { status: 'unavailable'; message: string }
  | { status: 'signedOut' }
  | { status: 'signedIn'; user: SessionUser };

async function readSession(signal: AbortSignal) {
  try {
    return await auth.session(signal);
  } catch (error) {
    if (error instanceof AuthError && error.status === 401) return null;
    throw error;
  }
}

export function useSession() {
  const cache = useQueryClient();
  const session = useQuery({
    queryKey: sessionKey,
    queryFn: ({ signal }) => readSession(signal),
    staleTime: 0,
    retry: false,
  });

  const restore = useCallback(() => {
    cache.removeQueries({ queryKey: accountsKey });
    cache.removeQueries({ queryKey: prospectsKey });
    void cache.invalidateQueries({ queryKey: sessionKey });
  }, [cache]);

  const state: SessionState = session.isError
    ? { status: 'unavailable', message: session.error.message }
    : session.isPending
      ? { status: 'loading' }
      : session.data
        ? { status: 'signedIn', user: session.data }
        : { status: 'signedOut' };

  async function saveSession(user: SessionUser | null) {
    await cache.cancelQueries({ queryKey: sessionKey });
    cache.removeQueries({ queryKey: accountsKey });
    cache.removeQueries({ queryKey: prospectsKey });
    cache.setQueryData(sessionKey, user);
  }

  async function login(credentials: Credentials) {
    await saveSession(await auth.login(credentials));
  }

  async function logout() {
    await auth.logout();
    await saveSession(null);
  }

  return { state, restore, login, logout };
}
