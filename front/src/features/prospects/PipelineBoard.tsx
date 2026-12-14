import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';
import { statuses, type Prospect } from './prospectTypes';

export function PipelineBoard({ user }: { user: SessionUser }) {
  return <>
    <header className="prospects-heading"><h1>Pipeline commercial</h1></header>
    <div className="pipeline-board">
      {Object.entries(statuses).map(([stage, label]) =>
        <PipelineColumn key={stage} user={user} stage={stage} label={label} />)}
    </div>
  </>;
}

function PipelineColumn({ user, stage, label }: { user: SessionUser; stage: string; label: string }) {
  const [page, setPage] = useState(1);
  const cache = useQueryClient();
  const key = [...prospectsKey, user.id];
  const records = useQuery({
    queryKey: [...key, 'pipeline', stage, page],
    queryFn: ({ signal }) => prospectsApi.list('', '', page, signal, stage),
  });
  const change = useMutation({
    mutationFn: ({ prospect, target }: { prospect: Prospect; target: string }) =>
      prospectsApi.transition(prospect.id, target, prospect.version),
    onSettled: () => cache.invalidateQueries({ queryKey: key }),
  });
  const targets = stage === 'new' ? ['contacted'] : stage === 'contacted' ? ['qualified', 'lost'] : [];
  return <section className="prospect-board prospect-sheet" aria-label={label}>
    <h2>{label} {records.data && <small>({records.data.total})</small>}</h2>
    {records.isPending && <p role="status">Chargement…</p>}
    {records.isError && <button onClick={() => void records.refetch()}>Réessayer</button>}
    {change.isError && <p role="alert">{change.error.message}</p>}
    {records.data?.items.length === 0 && <p>Aucun prospect sur cette page.</p>}
    {records.data?.items.map(prospect => <article key={prospect.id} className="pipeline-card">
      <Link to={`/prospects/${prospect.id}`}>{prospect.fullName}</Link>
      <p>{prospect.ownerName}</p>
      {user.role === 'account_manager' && targets.map(target => <button key={target}
        className="prospects-button neutral" disabled={change.isPending}
        onClick={() => change.mutate({ prospect, target })}>{statuses[target]}</button>)}
    </article>)}
    <div className="prospect-form-actions">
      {page > 1 && <button onClick={() => setPage(page - 1)}>Précédente</button>}
      {records.data && page * records.data.perPage < records.data.total &&
        <button onClick={() => setPage(page + 1)}>Suivante</button>}
    </div>
  </section>;
}
