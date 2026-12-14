import { useEffect, useState } from 'react';
import { AdminWorkspace } from './features/accounts/AdminWorkspace';
import { AccountLinkPage, type AccountLink } from './features/auth/AccountLinkPage';
import { AccountPanel } from './features/auth/AccountPanel';
import { LoginForm } from './features/auth/LoginForm';
import { useSession } from './features/auth/useSession';

function readAccountLink(): AccountLink | null {
  const route = window.location.hash.match(/^#(activation|reinitialisation)\/([^/]+)$/);
  return route ? { action: route[1] === 'activation' ? 'activate' : 'reset-password', token: route[2] } : null;
}

export function App() {
  const { state, restore, login, logout } = useSession();
  const [link, setLink] = useState(readAccountLink);
  const [administration, setAdministration] = useState(false);

  useEffect(() => {
    const locationChanged = () => setLink(readAccountLink());
    window.addEventListener('hashchange', locationChanged);
    return () => window.removeEventListener('hashchange', locationChanged);
  }, []);

  if (!link && administration && state.status === 'signedIn' && state.user.role === 'admin') {
    return <AdminWorkspace user={state.user} onBack={() => setAdministration(false)} onExpired={restore}
      onLogout={async () => { await logout(); setAdministration(false); }} />;
  }

  return (
    <div className="workspace">
      <header className="workspace-brand">
        <div className="brand-mark" aria-hidden="true">ACC</div>
        <div>
          <p className="brand-name">Agossou Courtage <br />&amp; Conseil</p>
          <p className="workspace-name">Espace prospects et devis</p>
        </div>
      </header>
      <main className="workspace-main">
        {link && <AccountLinkPage key={link.token} link={link} onBack={() => {
          window.history.replaceState(null, '', window.location.pathname + window.location.search);
          setLink(null);
          restore();
        }} />}
        {!link && state.status === 'loading' && <p role="status">Ouverture de l’espace…</p>}
        {!link && state.status === 'unavailable' && (
          <section className="auth-panel" aria-labelledby="auth-title">
            <h1 id="auth-title">Espace indisponible</h1>
            <p role="alert">{state.message}</p>
            <button className="primary-button" type="button" onClick={() => restore()}>Réessayer</button>
          </section>
        )}
        {!link && state.status === 'signedOut' && <LoginForm onLogin={login} />}
        {!link && state.status === 'signedIn' && (
          <AccountPanel user={state.user} onLogout={logout} onAdmin={() => setAdministration(true)} />
        )}
      </main>
    </div>
  );
}
