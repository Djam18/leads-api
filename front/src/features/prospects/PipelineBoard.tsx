import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';
import { lines, statuses, type Prospect } from './prospectTypes';

const transitions = {
  new: [{ target: 'contacted', label: 'Marquer comme contacté' }],
  contacted: [
    { target: 'qualified', label: 'Qualifier' },
    { target: 'lost', label: 'Marquer comme perdu' },
  ],
};

export function PipelineBoard({ user }: { user: SessionUser }) {
  const [params, setParams] = useSearchParams();
  const stageFilter = params.get('statut') ?? '';
  const stages = Object.entries(statuses);
  const selected = stages.some(([stage]) => stage === stageFilter) ? stageFilter : '';
  return <>
    <header className="prospects-heading"><h1>Pipeline commercial</h1></header>
    <label className="pipeline-filter">Statut
      <select value={selected} onChange={event => setParams(event.target.value ? { statut: event.target.value } : {}, { replace: true })}>
        <option value="">Tous les statuts</option>
        {stages.map(([stage, label]) => <option key={stage} value={stage}>{label}</option>)}
      </select>
    </label>
    <div className="pipeline-board">
      {stages.filter(([stage]) => !selected || stage === selected).map(([stage, label]) =>
        <PipelineColumn key={stage} user={user} stage={stage} label={label} />)}
    </div>
  </>;
}

function PipelineColumn({ user, stage, label }: { user: SessionUser; stage: string; label: string }) {
  const [page, setPage] = useState(1);
  const cache = useQueryClient();
  const key = [...prospectsKey, user.id];
  const queryKey = [...key, 'pipeline', stage, page];
  const records = useQuery({
    queryKey,
    queryFn: ({ signal }) => prospectsApi.list('', '', page, signal, stage),
  });
  const change = useMutation({
    mutationFn: ({ prospect, target }: { prospect: Prospect; target: string }) =>
      prospectsApi.transition(prospect.id, target, prospect.version),
    onSettled: async () => {
      await cache.invalidateQueries({ queryKey: key });
      const refreshed = cache.getQueryData<typeof records.data>(queryKey);
      if (refreshed) setPage(Math.min(page, Math.max(1, Math.ceil(refreshed.total / refreshed.perPage))));
    },
  });
  const targets = stage === 'new' || stage === 'contacted' ? transitions[stage] : [];
  const lastPage = records.data ? Math.max(1, Math.ceil(records.data.total / records.data.perPage)) : 1;
  return <section className="prospect-board prospect-sheet pipeline-lane" aria-label={label}>
    <h2>{label} {records.data && <small>({records.data.total})</small>}</h2>
    {records.isPending && <p className="ui-state pending" role="status">Chargement de la colonne…</p>}
    {records.isError && <div className="ui-state error" role="alert">
      <p>Colonne indisponible.</p>
      <button className="prospects-button neutral" onClick={() => void records.refetch()}>Réessayer</button>
    </div>}
    {change.isError && <p className="ui-state error" role="alert">{change.error.message}</p>}
    {change.isSuccess && <p className="ui-state success" role="status">Statut mis à jour.</p>}
    {records.data?.items.length === 0 && <p>Aucun prospect dans cette colonne.</p>}
    {records.data?.items.map(prospect => <article key={prospect.id} className="pipeline-card">
      <Link to={`/prospects/${prospect.id}`}>{prospect.fullName}</Link>
      <p>{lines[prospect.lineOfInterest]} · {prospect.ownerName}</p>
      {user.role === 'account_manager' && targets.map(({ target, label }) => <button key={target}
        className="prospects-button neutral" disabled={change.isPending}
        onClick={() => change.mutate({ prospect, target })}>{label}</button>)}
    </article>)}
    {(page > 1 || lastPage > 1) && <nav className="pipeline-pagination" aria-label={`Pagination · ${label}`}>
      <span>{records.data ? `Page ${page} sur ${lastPage}` : `Page ${page}`}</span>
      {page > 1 && <button className="prospects-button neutral" disabled={change.isPending}
        onClick={() => setPage(records.data ? Math.min(page - 1, lastPage) : page - 1)}>Précédente</button>}
      {page < lastPage && <button className="prospects-button neutral" disabled={change.isPending}
        onClick={() => setPage(page + 1)}>Suivante</button>}
    </nav>}
  </section>;
}
