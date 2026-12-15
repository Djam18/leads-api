import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { followUpsApi, type FollowUp } from '@/api/followUps';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';

export function OverdueFollowUps({ user }: { user: SessionUser }) {
  const [owner, setOwner] = useState('');
  const [page, setPage] = useState(1);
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
    <label>Gestionnaire<select value={owner} onChange={event => { setOwner(event.target.value); setPage(1); }}>
      <option value="">Tous les gestionnaires</option>
      {owners.data?.map(person => <option key={person.id} value={person.id}>{person.fullName}</option>)}
    </select></label>
    {overdue.isPending && <p role="status">Chargement…</p>}
    {(owners.error || overdue.error) && <p role="alert">{(owners.error || overdue.error)?.message}</p>}
    {overdue.data?.items.length === 0 && <p>Aucune relance en retard sur cette page.</p>}
    <div className="pipeline-board">
      {[...groups].map(([id, entries]) => <section className="prospect-board prospect-sheet" key={id}>
        <h2>{entries[0].ownerName}</h2>
        <ul className="prospect-timeline">{entries.map(entry => <li key={entry.id}>
          <Link to={`/prospects/${entry.prospectId}`}>{entry.prospectName}</Link>
          <p>{entry.reason}</p>
          <time dateTime={entry.dueAt}>{entry.dueAt.split('-').reverse().join('/')}</time>
        </li>)}</ul>
      </section>)}
    </div>
    {page > 1 && <button onClick={() => setPage(page - 1)}>Précédente</button>}
    {overdue.data?.hasNext && <button onClick={() => setPage(page + 1)}>Suivante</button>}
  </>;
}
