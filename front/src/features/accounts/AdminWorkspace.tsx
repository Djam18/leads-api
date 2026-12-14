import { UserRoundPlus } from 'lucide-react';
import { useState } from 'react';
import type { SessionUser } from '@/features/auth/authTypes';
import { AccountDetail } from './AccountDetail';
import { AccountDialog, type AccountDialogMode } from './AccountDialog';
import { AccountDirectory } from './AccountDirectory';
import type { CabinetAccount } from './accountTypes';
import { useDirectory } from './useDirectory';
import './accounts.css';

export function AdminWorkspace({ user, onBack, onLogout, onExpired }: {
  user: SessionUser;
  onBack: () => void;
  onLogout: () => Promise<void>;
  onExpired: () => void;
}) {
  const directory = useDirectory(user.id, onExpired);
  const [dialog, setDialog] = useState<AccountDialogMode>();
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  function saved(account: CabinetAccount, message: string) {
    setDialog(undefined);
    setNotice(message);
    directory.refresh(account, dialog?.type === 'invite');
    if (account.id === user.id && (account.role !== user.role || account.status === 'DISABLED')) {
      onExpired();
    }
  }

  return (
    <div className="admin-workspace">
      <header className="admin-header">
        <div className="admin-brand"><strong aria-hidden="true">ACC</strong><span>Agossou Courtage &amp; Conseil</span></div>
        <nav aria-label="Session">
          <button onClick={onBack}>Votre compte</button>
          <button onClick={() => { void onLogout().catch((reason: Error) => setError(reason.message)); }}>Se déconnecter</button>
        </nav>
      </header>
      <main className="admin-main">
        <div className="admin-title">
          <div><h1>Administration des comptes</h1><p>Gérez les accès au portail du cabinet.</p></div>
          <button className="account-primary account-icon-button" onClick={() => { setNotice(''); setDialog({ type: 'invite' }); }}><UserRoundPlus size={18} aria-hidden="true" /> Inviter un utilisateur</button>
        </div>
        {notice && <p className="admin-notice" role="status">{notice}</p>}
        {error && <p className="form-error" role="alert">{error}</p>}
        <div className="admin-register">
          <AccountDirectory directory={directory} />
          <AccountDetail account={directory.selected} open={setDialog} />
        </div>
      </main>
      {dialog && <AccountDialog mode={dialog} onSaved={saved} onClose={() => setDialog(undefined)} onExpired={onExpired} />}
    </div>
  );
}
