import { useCallback, useEffect, useState } from 'react';
import { auth, AuthError } from '../../api/auth';
import type { AuthSession, Credentials } from './authTypes';

type SessionState =
  | { status: 'loading' }
  | { status: 'unavailable'; message: string }
  | { status: 'signedOut' }
  | { status: 'signedIn'; session: AuthSession };

let initialSession: Promise<AuthSession> | undefined;

export function useSession() {
  const [state, setState] = useState<SessionState>({ status: 'loading' });

  const restore = useCallback((isActive: () => boolean = () => true) => {
    setState({ status: 'loading' });
    const request = initialSession ??= auth.refresh().finally(() => {
      initialSession = undefined;
    });
    request.then((session) => {
      if (isActive()) setState({ status: 'signedIn', session });
    }, (error: unknown) => {
      if (!isActive()) return;
      if (error instanceof AuthError && error.status === 401) {
        setState({ status: 'signedOut' });
      } else {
        setState({
          status: 'unavailable',
          message: error instanceof Error ? error.message : 'Le service est indisponible.',
        });
      }
    });
  }, []);

  useEffect(() => {
    let active = true;
    restore(() => active);
    return () => {
      active = false;
    };
  }, [restore]);

  async function login(credentials: Credentials) {
    const session = await auth.login(credentials);
    setState({ status: 'signedIn', session });
  }

  async function logout(accessToken: string) {
    await auth.logout(accessToken);
    setState({ status: 'signedOut' });
  }

  return { state, restore, login, logout };
}
