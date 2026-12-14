import { useState, type FormEvent } from 'react';
import { ChevronLeft, ChevronRight, RefreshCw, Search } from 'lucide-react';
import { roleLabels } from '@/features/auth/authTypes';
import { statusLabels, type AccountStatus } from './accountTypes';
import type { useDirectory } from './useDirectory';

export function AccountDirectory({ directory }: { directory: ReturnType<typeof useDirectory> }) {
  const { result, request, selected, filter, refresh, setPage, setSelectedId } = directory;
  const pending = request.isFetching;
  const movingPage = request.isPlaceholderData;
  const filterKey = JSON.stringify([directory.query, directory.status]);

  return (
    <section className="directory-panel" aria-labelledby="directory-title" aria-busy={pending}>
      <div className="directory-title">
        <h2 id="directory-title">Comptes du cabinet</h2>
        <div className="directory-meta">
          {result && <span className="directory-count" aria-live="polite">{result.total} {result.total === 1 ? 'compte' : 'comptes'}</span>}
          <button className="account-secondary account-icon-button" disabled={pending} onClick={() => refresh()}>
            <RefreshCw size={15} aria-hidden="true" /> Actualiser
          </button>
        </div>
      </div>
      <DirectoryFilters key={filterKey} query={directory.query} status={directory.status} onFilter={filter} />
      {request.isError && <div className="directory-empty" role="alert">{request.error.message} <button className="account-secondary" onClick={() => refresh()}>Réessayer</button></div>}
      {request.isPending && <p className="directory-empty" role="status">Chargement des comptes…</p>}
      {result && (result.items.length ? <>
        <table className="account-table">
          <thead><tr><th scope="col">Compte</th><th scope="col">Rôle</th><th scope="col">Statut</th></tr></thead>
          <tbody>{result.items.map(account => (
            <tr key={account.id} data-selected={account.id === selected?.id}>
              <th scope="row"><button className="account-row-target" aria-pressed={account.id === selected?.id} disabled={movingPage}
                onClick={() => {
                  setSelectedId(account.id);
                  if (window.matchMedia('(max-width: 960px)').matches) {
                    window.requestAnimationFrame(() => document.getElementById('account-inspector-title')?.focus());
                  }
                }} id={`account-row-${account.id}`}>
                <strong>{account.fullName}</strong><span>{account.email}</span>
              </button></th>
              <td>{roleLabels[account.role]}</td>
              <td><span className="status-label" data-status={account.status}>{statusLabels[account.status]}</span></td>
            </tr>
          ))}</tbody>
        </table>
        {(result.page > 1 || result.total > result.perPage) && <nav className="directory-pagination" aria-label="Pagination des comptes">
          <button className="account-secondary account-icon-button" disabled={movingPage || result.page === 1} onClick={() => setPage(result.page - 1)}><ChevronLeft size={16} aria-hidden="true" /> Précédente</button>
          <div className="directory-page-summary" aria-live="polite">
            <span>{movingPage ? 'Chargement de la page…' : <>Page {result.page} sur {Math.max(1, Math.ceil(result.total / result.perPage))}</>}</span>
            {!movingPage && <span>{(result.page - 1) * result.perPage + 1}–{Math.min(result.page * result.perPage, result.total)} sur {result.total} comptes</span>}
          </div>
          <button className="account-secondary account-icon-button" disabled={movingPage || result.total <= result.page * result.perPage} onClick={() => setPage(result.page + 1)}>Suivante <ChevronRight size={16} aria-hidden="true" /></button>
        </nav>}
      </> : <div className="directory-empty">
        <p>{directory.query || directory.status ? 'Aucun compte ne correspond à ces filtres.' : 'Le registre est vide.'}</p>
        {(directory.query || directory.status) && <button className="account-secondary" onClick={() => filter('', '')}>Effacer les filtres</button>}
      </div>)}
    </section>
  );
}


function DirectoryFilters({ query, status, onFilter }: {
  query: string;
  status: AccountStatus | '';
  onFilter: (query: string, status: AccountStatus | '') => void;
}) {
  const [draft, setDraft] = useState(query);
  function submit(event: FormEvent) {
    event.preventDefault();
    onFilter(draft.trim(), status);
  }

  return (
    <form className="directory-filters" onSubmit={submit}>
      <label>Rechercher<input type="search" value={draft} maxLength={254} onChange={event => setDraft(event.target.value)}
        placeholder="Nom ou adresse e-mail" /></label>
      <label>Statut<select value={status} onChange={event => onFilter(draft.trim(), event.target.value as AccountStatus | '')}>
        <option value="">Tous les statuts</option>
        {Object.entries(statusLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
      </select></label>
      <button className="account-secondary account-icon-button" type="submit"><Search size={16} aria-hidden="true" /> Rechercher</button>
    </form>
  );
}
