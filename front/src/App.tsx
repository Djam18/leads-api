import { AccountPanel } from './features/auth/AccountPanel';
import { LoginForm } from './features/auth/LoginForm';
import { useSession } from './features/auth/useSession';

export function App() {
  const { state, restore, login, logout } = useSession();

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
        {state.status === 'loading' && <p role="status">Ouverture de l’espace…</p>}
        {state.status === 'unavailable' && (
          <section className="auth-panel" aria-labelledby="auth-title">
            <h1 id="auth-title">Espace indisponible</h1>
            <p role="alert">{state.message}</p>
            <button className="primary-button" type="button" onClick={() => restore()}>Réessayer</button>
          </section>
        )}
        {state.status === 'signedOut' && <LoginForm onLogin={login} />}
        {state.status === 'signedIn' && (
          <AccountPanel user={state.session.user} onLogout={() => logout(state.session.accessToken)} />
        )}
      </main>
    </div>
  );
}
