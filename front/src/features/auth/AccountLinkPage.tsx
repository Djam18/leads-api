import { useState, type FormEvent } from 'react';
import { auth } from '../../api/auth';

export interface AccountLink {
  action: 'activate' | 'reset-password';
  token: string;
}

export function AccountLinkPage({ link, onBack }: { link: AccountLink; onBack: () => void }) {
  const [error, setError] = useState('');
  const [pending, setPending] = useState(false);
  const [completed, setCompleted] = useState(false);
  const activate = link.action === 'activate';

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;
    const fields = new FormData(event.currentTarget);
    const password = String(fields.get('new-password') ?? '');
    if (password !== fields.get('confirmation')) {
      setError('Les deux mots de passe doivent être identiques.');
      return;
    }
    setError('');
    setPending(true);
    try {
      await auth.completeLink(link.action, link.token, password);
      window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
      setCompleted(true);
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Ce lien est indisponible.');
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="auth-panel account-link-panel" aria-labelledby="auth-title">
      <h1 id="auth-title">{completed ? (activate ? 'Compte activé' : 'Mot de passe modifié')
        : (activate ? 'Activer votre compte' : 'Réinitialiser votre mot de passe')}</h1>
      {completed ? <><p>Vous pouvez vous connecter avec votre nouveau mot de passe.</p>
        <button className="primary-button" onClick={onBack}>Aller à la connexion</button></> : (
        <form onSubmit={submit} aria-busy={pending}>
          <p id="password-help">Choisissez un mot de passe de 12 à 72 caractères.</p>
          <div className="field"><label htmlFor="new-password">Nouveau mot de passe</label>
            <input id="new-password" name="new-password" type="password" autoComplete="new-password" minLength={12} maxLength={72} aria-describedby="password-help" required /></div>
          <div className="field"><label htmlFor="confirmation">Confirmer le mot de passe</label>
            <input id="confirmation" name="confirmation" type="password" autoComplete="new-password" minLength={12} maxLength={72} required /></div>
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="primary-button" disabled={pending}>{activate ? 'Activer mon compte' : 'Enregistrer le mot de passe'}</button>
          <button type="button" className="account-link-back" onClick={onBack}>Retour à la connexion</button>
        </form>
      )}
    </section>
  );
}
