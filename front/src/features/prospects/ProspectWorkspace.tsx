import { OverdueFollowUps } from './OverdueFollowUps';
import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router';
import type { SessionUser } from '@/features/auth/authTypes';
import { PipelineBoard } from './PipelineBoard';
import { ProspectDetail } from './ProspectDetail';
import { ProspectDirectory } from './ProspectDirectory';
import { ProspectForm } from './ProspectForm';
import './prospects.css';

export function ProspectWorkspace({ user, onLogout }: { user: SessionUser; onLogout: () => Promise<void> }) {
  const [error, setError] = useState('');
  const { prospectId } = useParams();
  const { search } = useLocation();

  return (
    <div className="prospect-workspace">
      <header className="prospect-masthead">
        <Link className="prospect-brand" to="/"><strong aria-hidden="true">ACC</strong><span>Agossou Courtage &amp; Conseil</span></Link>
        <nav aria-label="Espace de travail">
          <Link aria-current={prospectId !== 'pipeline' && prospectId !== 'relances' ? 'page' : undefined} to="/prospects">Prospects</Link>
          <Link aria-current={prospectId === 'pipeline' ? 'page' : undefined} to="/prospects/pipeline">Pipeline</Link>
          {(user.role === "admin" || user.role === "sales_manager") && <Link aria-current={prospectId === 'relances' ? 'page' : undefined} to="/prospects/relances">Retards</Link>}
          {user.role === 'admin' && <Link to="/admin/comptes">Comptes</Link>}
          <button onClick={() => { void onLogout().catch((failure: unknown) =>
            setError(failure instanceof Error ? failure.message : 'Déconnexion indisponible.')); }}>Se déconnecter</button>
        </nav>
      </header>
      <main className="prospect-main">
        {error && <p role="alert" className="form-error">{error}</p>}
        {!prospectId ? <ProspectDirectory user={user} /> : prospectId === 'relances' ? <OverdueFollowUps user={user} /> : prospectId === 'pipeline' ? <PipelineBoard user={user} /> : prospectId === 'nouveau' ? <>
          <Link className="prospect-back" to={{ pathname: '/prospects', search }}>← Registre des prospects</Link>
          <header className="prospects-heading"><div><h1>Nouveau prospect</h1><p>Enregistrer les coordonnées et le besoin du contact.</p></div></header>
          <section className="prospect-board prospect-sheet prospect-create"><ProspectForm user={user} /></section>
        </> : <ProspectDetail key={prospectId} user={user} id={prospectId} />}
      </main>
    </div>
  );
}
