import { useState, type FormEvent } from 'react';
import { roleLabels } from '../auth/authTypes';
import { statusLabels, type AccountStatus } from './accountTypes';
import type { useDirectory } from './useDirectory';

export function AccountDirectory({ directory }: { directory: ReturnType<typeof useDirectory> }) {
  const { result, pending, error, selected, filter, refresh, setPage, setSelectedId } = directory;
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState<AccountStatus | ''>('');

  function submit(event: FormEvent) {
    event.preventDefault();
    filter(query.trim(), status);
  }

  function clear() {
    setQuery('');
    setStatus('');
    filter('', '');
  }

  return (
    <section className="directory-panel" aria-labelledby="directory-title" aria-busy={pending}>
      <div className="directory-title">
        <h2 id="directory-title">Comptes du cabinet</h2>
        <div className="directory-meta">
          {result && <span className="directory-count" aria-live="polite">{result.total} {result.total === 1 ? 'compte' : 'comptes'}</span>}
          <button className="account-secondary" disabled={pending} onClick={() => refresh()}>Actualiser</button>
        </div>
      </div>
      <form className="directory-filters" onSubmit={submit}>
        <label>Rechercher<input type="search" value={query} maxLength={254} onChange={event => setQuery(event.target.value)} placeholder="Nom ou adresse e-mail" /></label>
        <label>Statut<select value={status} onChange={event => {
          const next = event.target.value as AccountStatus | '';
          setStatus(next);
          filter(query.trim(), next);
        }}>
          <option value="">Tous les statuts</option>
          {Object.entries(statusLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
        </select></label>
        <button className="account-secondary" type="submit">Rechercher</button>
      </form>
      {error && <div className="directory-empty" role="alert">{error} <button className="account-secondary" onClick={() => refresh()}>Réessayer</button></div>}
      {!result && pending && <p className="directory-empty" role="status">Chargement des comptes…</p>}
      {result && !error && (result.items.length ? <>
        <table className="account-table">
          <thead><tr><th scope="col">Compte</th><th scope="col">Rôle</th><th scope="col">Statut</th></tr></thead>
          <tbody>{result.items.map(account => (
            <tr key={account.id} data-selected={account.id === selected?.id}>
              <th scope="row"><button className="account-row-target" aria-pressed={account.id === selected?.id}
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
          <button className="account-secondary" disabled={pending || result.page === 1} onClick={() => setPage(result.page - 1)}>Précédente</button>
          <span>Page {result.page} sur {Math.max(1, Math.ceil(result.total / result.perPage))}</span>
          <button className="account-secondary" disabled={pending || result.total <= result.page * result.perPage} onClick={() => setPage(result.page + 1)}>Suivante</button>
        </nav>}
      </> : <div className="directory-empty">
        <p>{directory.query || directory.status ? 'Aucun compte ne correspond à ces filtres.' : 'Le registre est vide.'}</p>
        {(directory.query || directory.status) && <button className="account-secondary" onClick={clear}>Effacer les filtres</button>}
      </div>)}
    </section>
  );
}
