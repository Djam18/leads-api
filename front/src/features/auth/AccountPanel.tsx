import { useState } from 'react';
import { roleLabels, type AuthSession } from './authTypes';

interface Props {
  user: AuthSession['user'];
  onLogout: () => Promise<void>;
}

export function AccountPanel({ user, onLogout }: Props) {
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
      {error && <p className="form-error" role="alert">{error}</p>}
      <button className="primary-button" type="button" disabled={pending} onClick={signOut}>
        {pending ? 'Déconnexion en cours…' : 'Se déconnecter'}
      </button>
    </section>
  );
}
