import { roleLabels } from '@/features/auth/authTypes';
import { actionLabels, type AccountDialogMode } from './AccountDialog';
import { statusLabels, type AccountAction, type AccountStatus, type CabinetAccount } from './accountTypes';

const actions: Record<AccountStatus, AccountAction[]> = {
  INVITED: ['invite'],
  ACTIVE: ['reset-password', 'disable'],
  LOCKED: ['unlock', 'reset-password', 'disable'],
  DISABLED: ['enable'],
};

const deliveryLabels = {
  queued: 'En attente d’envoi',
  sent: 'Envoyé',
  failed: 'Échec de livraison',
  expired: 'Lien expiré',
  cancelled: 'Envoi annulé',
};

export function AccountDetail({ account, open }: { account?: CabinetAccount; open: (mode: AccountDialogMode) => void }) {
  return (
    <aside className="account-inspector" aria-labelledby="account-inspector-title">
      <h2 id="account-inspector-title" tabIndex={-1}>Fiche du compte</h2>
      {account ? <>
        <button className="inspector-return" onClick={() => document.getElementById(`account-row-${account.id}`)?.focus()}>
          Retour au registre
        </button>
        <div className="inspector-identity">
          <span className="account-monogram" aria-hidden="true">{account.fullName.split(/\s+/).slice(0, 2).map(word => Array.from(word)[0]).join('').toUpperCase()}</span>
          <div><strong>{account.fullName}</strong><span>{account.email}</span></div>
        </div>
        <dl className="inspector-facts">
          <div><dt>Rôle</dt><dd>{roleLabels[account.role]}</dd></div>
          <div><dt>Statut</dt><dd><span className="status-label" data-status={account.status}>{statusLabels[account.status]}</span></dd></div>
          {account.delivery && <div>
            <dt>{account.delivery.purpose === 'invite' ? 'Invitation' : 'Réinitialisation'}</dt>
            <dd data-mail-state={account.delivery.state}>{deliveryLabels[account.delivery.state]}</dd>
          </div>}
        </dl>
        <div className="inspector-actions">
          <button className="account-secondary" onClick={() => open({ type: 'edit', account })}>Modifier le compte</button>
          {actions[account.status].map(action => <button key={action} className={action === 'disable' ? 'account-secondary account-warn' : 'account-secondary'}
            onClick={() => open({ type: 'action', account, action })}>{actionLabels[action]}</button>)}
        </div>
      </> : <p>Choisissez un compte dans le registre pour afficher ses informations et les actions disponibles.</p>}
    </aside>
  );
}
