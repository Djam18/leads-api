import { useState, type FormEvent } from 'react';
import { AuthError } from '../../api/auth';
import type { Credentials } from './authTypes';

interface Props {
  onLogin: (credentials: Credentials) => Promise<void>;
}

export function LoginForm({ onLogin }: Props) {
  const [pending, setPending] = useState(false);
  const [visible, setVisible] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;

    const values = new FormData(event.currentTarget);
    setError('');
    setPending(true);
    try {
      await onLogin({
        email: String(values.get('email') ?? ''),
        password: String(values.get('password') ?? ''),
      });
    } catch (failure) {
      if (failure instanceof AuthError && failure.code === 'AUTH_INVALID') {
        setError('Connexion refusée. Vérifiez votre adresse e-mail et votre mot de passe, puis réessayez.');
      } else {
        setError(failure instanceof Error ? failure.message : 'Connexion indisponible.');
      }
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="auth-panel" aria-labelledby="auth-title">
      <h1 id="auth-title">Se connecter</h1>
      <form onSubmit={submit} aria-busy={pending}>
        <div className="field">
          <label htmlFor="email">Adresse e-mail</label>
          <input id="email" name="email" type="email" autoComplete="username" maxLength={254} required />
        </div>
        <div className="field">
          <label htmlFor="password">Mot de passe</label>
          <div className="password-field">
            <input id="password" name="password" type={visible ? 'text' : 'password'}
              autoComplete="current-password" maxLength={72} required />
            <button type="button" className="password-toggle" aria-controls="password"
              onClick={() => setVisible(!visible)}>
              {visible ? 'Masquer' : 'Afficher'}
            </button>
          </div>
        </div>
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="primary-button" disabled={pending}>
          {pending ? 'Connexion en cours…' : 'Se connecter'}
        </button>
      </form>
    </section>
  );
}
