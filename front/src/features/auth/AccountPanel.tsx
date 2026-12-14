import { Link } from 'react-router';
import { useState } from 'react';
import { roleLabels, type SessionUser } from './authTypes';

interface Props {
  user: SessionUser;
  onLogout: () => Promise<void>;
  onAdmin: () => void;
}

export function AccountPanel({ user, onLogout, onAdmin }: Props) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  async function signOut() {
    setPending(true);
    setError('');
    try {
      await onLogout();
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Déconnexion indisponible.');
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="auth-panel" aria-labelledby="auth-title">
      <h1 id="auth-title">Votre compte</h1>
      <dl className="account-details">
        <div><dt>Nom</dt><dd>{user.fullName}</dd></div>
        <div><dt>Adresse e-mail</dt><dd>{user.email}</dd></div>
        <div><dt>Rôle</dt><dd>{roleLabels[user.role]}</dd></div>
      </dl>
      <Link to="/prospects" className="account-secondary account-panel-admin account-return">Voir les prospects</Link>
      {user.role === 'admin' && <button className="account-secondary account-panel-admin" type="button" onClick={onAdmin}>Administrer les comptes</button>}
      {error && <p className="form-error" role="alert">{error}</p>}
      <button className="primary-button" type="button" disabled={pending} onClick={signOut}>
        {pending ? 'Déconnexion en cours…' : 'Se déconnecter'}
      </button>
    </section>
  );
}
