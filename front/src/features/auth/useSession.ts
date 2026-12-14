import { useCallback, useEffect, useState } from 'react';
import { auth, AuthError } from '../../api/auth';
import type { SessionUser, Credentials } from './authTypes';

type SessionState =
  | { status: 'loading' }
  | { status: 'unavailable'; message: string }
  | { status: 'signedOut' }
  | { status: 'signedIn'; user: SessionUser };

let initialSession: Promise<SessionUser> | undefined;

export function useSession() {
  const [state, setState] = useState<SessionState>({ status: 'loading' });

  const restore = useCallback((isActive: () => boolean = () => true) => {
    setState({ status: 'loading' });
    const request = initialSession ??= auth.session().finally(() => {
      initialSession = undefined;
    });
    request.then((user) => {
      if (isActive()) setState({ status: 'signedIn', user });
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
    const user = await auth.login(credentials);
    setState({ status: 'signedIn', user });
  }

  async function logout() {
    await auth.logout();
    setState({ status: 'signedOut' });
  }

  return { state, restore, login, logout };
}
