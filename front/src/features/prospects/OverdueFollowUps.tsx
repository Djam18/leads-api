import { useQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router';
import { followUpsApi, type FollowUp } from '@/api/followUps';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';

export function OverdueFollowUps({ user }: { user: SessionUser }) {
  const [params, setParams] = useSearchParams();
  const owner = params.get('owner') ?? '';
  const rawPage = Number(params.get('page'));
  const page = Number.isSafeInteger(rawPage) && rawPage >= 1 && rawPage <= 2147483647 ? rawPage : 1;
  function select(nextOwner: string, nextPage: number) {
    setParams({ ...(nextOwner ? { owner: nextOwner } : {}), ...(nextPage > 1 ? { page: String(nextPage) } : {}) });
  }
  const key = [...prospectsKey, user.id];
  const allowed = user.role === 'admin' || user.role === 'sales_manager';
  const owners = useQuery({ queryKey: [...key, 'owners'], enabled: allowed,
    queryFn: ({ signal }) => prospectsApi.people('owners', signal) });
  const overdue = useQuery({ queryKey: [...key, 'overdue', owner, page], enabled: allowed,
    queryFn: ({ signal }) => followUpsApi.overdue(page, owner, signal) });
  if (!allowed) return <p role="alert">Accès réservé aux responsables du cabinet.</p>;
  const groups = new Map<string, FollowUp[]>();
  for (const entry of overdue.data?.items ?? []) {
    const group = groups.get(entry.ownerId) ?? [];
    group.push(entry);
    groups.set(entry.ownerId, group);
  }
  return <>
    <header className="prospects-heading"><h1>Relances en retard</h1></header>
    <label className="overdue-filter">Gestionnaire<select value={owner} onChange={event => select(event.target.value, 1)}>
      <option value="">Tous les gestionnaires</option>
      {owners.data?.map(person => <option key={person.id} value={person.id}>{person.fullName}</option>)}
    </select></label>
    {overdue.isPending && <p className="ui-state pending" role="status">Chargement des retards…</p>}
    {(owners.error || overdue.error) && <p className="ui-state error" role="alert">Retards indisponibles. <button className="prospects-button neutral" onClick={() => { void overdue.refetch(); void owners.refetch(); }}>Réessayer</button></p>}
    {overdue.data?.items.length === 0 && <p>Aucune relance en retard pour ce périmètre.</p>}
    <div className="overdue-groups">
      {[...groups].map(([id, entries]) => <section className="prospect-board prospect-sheet" key={id}>
        <h2>{entries[0].ownerName}</h2>
        <div className="overdue-table" tabIndex={0} role="region" aria-label={`Retards de ${entries[0].ownerName}`}>
          <table className="prospect-table"><thead><tr><th scope="col">Prospect</th><th scope="col">Échéance</th><th scope="col">Motif</th></tr></thead>
            <tbody>{entries.map(entry => <tr key={entry.id}>
              <th scope="row"><Link to={`/prospects/${entry.prospectId}`} state={{ overdueSearch: params.toString() }}>{entry.prospectName}</Link></th>
              <td><time className="prospect-status overdue-badge" dateTime={entry.dueAt}>{entry.dueAt.split('-').reverse().join('/')}</time></td>
              <td>{entry.reason}</td>
            </tr>)}</tbody>
          </table>
        </div>
      </section>)}
    </div>
    {page > 1 && <button onClick={() => select(owner, page - 1)}>Précédente</button>}
    {overdue.data?.hasNext && <button onClick={() => select(owner, page + 1)}>Suivante</button>}
  </>;
}
