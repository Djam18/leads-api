import { useEffect, useRef, useState, type FormEvent } from 'react';
import { accountsApi } from '@/api/accounts';
import { roleLabels } from '@/features/auth/authTypes';
import type { AccountAction, CabinetAccount, Role } from './accountTypes';

export type AccountDialogMode =
  | { type: 'invite' }
  | { type: 'edit'; account: CabinetAccount }
  | { type: 'action'; account: CabinetAccount; action: AccountAction };

export const actionLabels: Record<AccountAction, string> = {
  invite: 'Renvoyer l’invitation',
  disable: 'Désactiver le compte',
  enable: 'Réactiver le compte',
  unlock: 'Déverrouiller le compte',
  'reset-password': 'Réinitialiser le mot de passe',
};

const consequences: Record<AccountAction, string> = {
  invite: 'Un nouveau lien sera envoyé. Le lien précédent cessera de fonctionner.',
  disable: 'Les sessions ouvertes seront révoquées et le compte ne pourra plus se connecter.',
  enable: 'Le compte pourra se connecter à nouveau avec son mot de passe.',
  unlock: 'Le compte pourra réessayer de se connecter immédiatement.',
  'reset-password': 'Le compte recevra un lien valable une heure. Ses sessions seront révoquées dès que son mot de passe sera modifié.',
};

export function AccountDialog({ mode, onClose, onSaved, onExpired }: {
  mode: AccountDialogMode;
  onClose: () => void;
  onSaved: (account: CabinetAccount, message: string) => void;
  onExpired: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const account = mode.type !== 'invite' ? mode.account : undefined;
  const title = mode.type === 'action' ? actionLabels[mode.action] : mode.type === 'invite' ? 'Inviter un utilisateur' : 'Modifier le compte';

  useEffect(() => {
    const element = dialog.current;
    element?.showModal();
    return () => element?.close();
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;
    const values = new FormData(event.currentTarget);
    const fields = { fullName: String(values.get('fullName') ?? ''), role: String(values.get('role') ?? '') as Role };
    setPending(true);
    setError('');
    try {
      if (mode.type === 'invite') {
        const saved = await accountsApi.invite({ ...fields, email: String(values.get('email') ?? '') });
        onSaved(saved, 'Invitation mise en file d’envoi.');
      } else if (mode.type === 'edit') {
        onSaved(await accountsApi.update(mode.account.id, fields), 'Modifications enregistrées.');
      } else {
        const saved = await accountsApi.action(mode.account.id, mode.action);
        onSaved(saved, mode.action === 'invite' || mode.action === 'reset-password' ? 'Courriel mis en file d’envoi.' : 'Compte mis à jour.');
      }
    } catch (failure) {
      if (failure instanceof Error && 'status' in failure && failure.status === 401) onExpired();
      setError(failure instanceof Error ? failure.message : 'L’action a échoué.');
    } finally {
      setPending(false);
    }
  }

  return (
    <dialog className="account-dialog" ref={dialog} aria-labelledby="dialog-title"
      onCancel={event => { event.preventDefault(); if (!pending) onClose(); }}>
      <form onSubmit={submit} aria-busy={pending}>
        <h2 id="dialog-title">{title}</h2>
        {account && <p className="dialog-account"><strong>{account.fullName}</strong><br />{account.email}</p>}
        {mode.type === 'action' ? <p>{consequences[mode.action]}</p> : (
          <div className="dialog-fields">
            <label>Nom complet<input name="fullName" required maxLength={120} defaultValue={account?.fullName} /></label>
            {mode.type === 'invite' && <label>Adresse e-mail<input name="email" type="email" required maxLength={254} /></label>}
            <label>Rôle<select name="role" defaultValue={account?.role ?? 'assistant'}>
              {Object.entries(roleLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select></label>
          </div>
        )}
        {error && <p className="form-error" role="alert">{error}</p>}
        <div className="dialog-actions">
          <button type="button" className="account-secondary" onClick={onClose} disabled={pending}>Annuler</button>
          <button className={mode.type === 'action' && mode.action === 'disable' ? 'account-danger' : 'account-primary'} disabled={pending}>
            {pending ? 'En cours…' : mode.type === 'invite' ? 'Envoyer l’invitation' : mode.type === 'edit' ? 'Enregistrer' : title}
          </button>
        </div>
      </form>
    </dialog>
  );
}
