import { Link, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router';
import { AdminWorkspace } from './features/accounts/AdminWorkspace';
import { AccountLinkPage, type AccountLink } from './features/auth/AccountLinkPage';
import { AccountPanel } from './features/auth/AccountPanel';
import { LoginForm } from './features/auth/LoginForm';
import { ProspectWorkspace } from './features/prospects/ProspectWorkspace';
import { useSession } from './features/auth/useSession';

const administrationPath = '/admin/comptes';

function readAccountLink(hash: string): AccountLink | null {
  const route = hash.match(/^#(activation|reinitialisation)\/([^/]+)$/);
  return route ? { action: route[1] === 'activation' ? 'activate' : 'reset-password', token: route[2] } : null;
}

function SessionScreen({ administration = false, prospects = false }: { administration?: boolean; prospects?: boolean }) {
  const { state, restore, login, logout } = useSession();
  const location = useLocation();
  const navigate = useNavigate();
  const link = readAccountLink(location.hash);
  const user = state.status === 'signedIn' ? state.user : null;
  const forbidden = administration && user !== null && user.role !== 'admin';

  if (!link && prospects && user) {
    return <ProspectWorkspace user={user}
      onLogout={async () => { await logout(); void navigate('/', { replace: true }); }} />;
  }

  if (!link && administration && user?.role === 'admin') {
    return <AdminWorkspace user={user} onBack={() => navigate('/')} onExpired={restore}
      onLogout={async () => { await logout(); void navigate('/', { replace: true }); }} />;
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
          void navigate('/', { replace: true });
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
        {!link && forbidden && (
          <section className="auth-panel" aria-labelledby="auth-title">
            <h1 id="auth-title">Accès réservé</h1>
            <p>L’administration des comptes est réservée aux administrateurs du cabinet.</p>
            <Link to="/" className="account-secondary account-return">Revenir à votre compte</Link>
          </section>
        )}
        {!link && user && !administration && (
          <AccountPanel user={user} onLogout={logout} onAdmin={() => navigate(administrationPath)} />
        )}
      </main>
    </div>
  );
}

function LegacyAdministration() {
  const { search } = useLocation();
  return <Navigate to={administrationPath + search} replace />;
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<SessionScreen />} />
      <Route path="/admin" element={<LegacyAdministration />} />
      <Route path={administrationPath} element={<SessionScreen administration />} />
      <Route path="/prospects/:prospectId?" element={<SessionScreen prospects />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
