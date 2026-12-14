import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { ArrowLeft, ArrowRight, Search, UserRoundPlus } from 'lucide-react';
import { type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';
import { ProspectExportControl } from './ProspectExportControl';
import { lines, statuses, type Line } from './prospectTypes';

export function ProspectDirectory({ user }: { user: SessionUser }) {
  const [params, setParams] = useSearchParams();
  const q = (params.get('q') ?? '').trim().slice(0, 254);
  const rawLine = params.get('line') ?? '';
  const line = Object.hasOwn(lines, rawLine) ? rawLine as Line : '';
  const rawPage = Number(params.get('page'));
  const page = Number.isInteger(rawPage) && rawPage > 0 && rawPage <= 2147483647 ? rawPage : 1;
  const results = useQuery({
    queryKey: [...prospectsKey, user.id, 'list', q, line, page],
    queryFn: ({ signal }) => prospectsApi.list(q, line, page, signal),
    placeholderData: (previous, oldQuery) =>
      oldQuery?.queryKey[3] === q && oldQuery.queryKey[4] === line ? keepPreviousData(previous) : undefined,
  });

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const next = new URLSearchParams();
    const term = String(fields.get('search') ?? '').trim();
    const product = String(fields.get('line') ?? '');
    if (term) next.set('q', term);
    if (product) next.set('line', product);
    setParams(next);
  }

  function changePage(nextPage: number) {
    const next = new URLSearchParams(params);
    if (nextPage <= 1) next.delete('page');
    else next.set('page', String(nextPage));
    setParams(next);
  }

  const data = results.data;
  const pages = data ? Math.max(1, Math.ceil(data.total / data.perPage)) : 1;
  const busy = results.isPlaceholderData;
  const back = params.toString() ? `?${params}` : '';

  return (
    <>
      <header className="prospects-heading">
        <div><h1>Prospects</h1><p>Retrouver un contact et reprendre le suivi de son dossier.</p></div>
        <div className="prospects-heading-actions">
          {user.role === 'admin' && <ProspectExportControl userId={user.id} />}
          <Link className="prospects-button primary" to={{ pathname: '/prospects/nouveau', search: back }}><UserRoundPlus size={18} aria-hidden="true" /> Nouveau prospect</Link>
        </div>
      </header>
      <section className="prospect-board" aria-labelledby="register-title">
        <header className="prospect-board-head">
          <h2 id="register-title">Registre des contacts</h2>
          {data && <p className="prospect-tally" aria-live="polite">{data.total} {data.total === 1 ? 'prospect' : 'prospects'}</p>}
        </header>
        <form className="prospect-search" key={JSON.stringify([q, line])} onSubmit={search}>
          <label>Rechercher<input name="search" type="search" defaultValue={q} maxLength={254} placeholder="Nom, téléphone, e-mail ou branche" /></label>
          <label>Branche<select name="line" defaultValue={line}>
            <option value="">Toutes</option>
            {Object.entries(lines).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select></label>
          <button className="prospects-button neutral"><Search aria-hidden="true" size={16} /> Rechercher</button>
        </form>
        {results.isPending && <p className="prospect-empty" role="status">Chargement des prospects…</p>}
        {results.isError && <p className="prospect-empty" role="alert">{results.error.message} <button className="prospects-button neutral" onClick={() => void results.refetch()}>Réessayer</button></p>}
        {data && !results.isError && (data.items.length ? (
          <div className="prospect-table-wrap" aria-busy={busy}>
            <table className="prospect-table">
              <thead><tr><th scope="col">Contact</th><th scope="col">Branche</th><th scope="col">Gestionnaire</th><th scope="col" className="prospect-status-column">Statut</th></tr></thead>
              <tbody>{data.items.map(item => <tr key={item.id}>
                <th scope="row"><Link to={{ pathname: `/prospects/${item.id}`, search: back }}>{item.fullName}</Link><span>{item.phone}</span></th>
                <td>{lines[item.lineOfInterest]}<div className="prospect-status-mobile"><span className="prospect-status">{statuses[item.status] ?? item.status}</span></div></td>
                <td>{item.ownerName}</td>
                <td className="prospect-status-column"><span className="prospect-status">{statuses[item.status] ?? item.status}</span></td>
              </tr>)}</tbody>
            </table>
          </div>
        ) : <div className="prospect-empty">
          <p>{page > pages ? 'Cette page est hors du registre.' : q || line ? 'Aucun prospect ne correspond à ces filtres.' : 'Aucun prospect dans ce portefeuille.'}</p>
          {page > pages ? <button className="prospects-button neutral" onClick={() => changePage(pages)}>Dernière page disponible</button>
            : (q || line) && <button className="prospects-button neutral" onClick={() => setParams({})}>Effacer les filtres</button>}
        </div>)}
        {data && (busy || (pages > 1 && page <= pages)) && <nav className="prospect-pagination" aria-label="Pagination des prospects">
          <button className="prospects-button neutral" disabled={busy || page === 1} onClick={() => changePage(page - 1)}><ArrowLeft size={16} aria-hidden="true" /> Précédente</button>
          <span role="status">{busy ? 'Chargement…' : `Page ${page} sur ${pages}`}</span>
          <button className="prospects-button neutral" disabled={busy || page >= pages} onClick={() => changePage(page + 1)}>Suivante <ArrowRight size={16} aria-hidden="true" /></button>
        </nav>}
      </section>
    </>
  );
}
