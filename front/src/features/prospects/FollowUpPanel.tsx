import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import type { SessionUser } from '@/features/auth/authTypes';
import { followUpsApi } from '@/api/followUps';
import { prospectsKey } from '@/api/queryClient';

export function FollowUpPanel({ user, id }: { user: SessionUser; id: string }) {
  const cache = useQueryClient();
  const key = [...prospectsKey, user.id, 'follow-ups', id];
  const list = useQuery({ queryKey: key, queryFn: () => followUpsApi.list(id) });
  const plan = useMutation({
    mutationFn: (fields: { dueAt: string; reason: string }) => followUpsApi.plan(id, fields),
    onSuccess: () => cache.invalidateQueries({ queryKey: key }),
  });
  const complete = useMutation({
    mutationFn: (entry: string) => followUpsApi.complete(id, entry),
    onSuccess: () => cache.invalidateQueries({ queryKey: key }),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    plan.mutate({ dueAt: String(data.get('date')), reason: String(data.get('reason')) },
      { onSuccess: () => form.reset() });
  }

  const today = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Africa/Porto-Novo', dateStyle: 'short' }).format(new Date());

  return <section className="prospect-board prospect-sheet" aria-labelledby="follow-ups-title">
    <h2 id="follow-ups-title">Relances</h2>
    {user.role === 'account_manager' && <form className="note-form" onSubmit={submit}>
      <label>Date de relance<input type="date" name="date" required /></label>
      <label>Motif<input name="reason" required maxLength={300} /></label>
      <button className="prospects-button primary" disabled={plan.isPending}>Planifier la relance</button>
    </form>}
    {list.isPending && <p className="ui-state pending" role="status">Chargement des relances…</p>}
    {list.data?.length === 0 && <p>Aucune relance planifiée.</p>}
    {plan.isSuccess && <p className="ui-state success" role="status">Relance planifiée.</p>}
    {complete.isSuccess && <p className="ui-state success" role="status">Relance terminée.</p>}
    {(list.error || plan.error || complete.error) && <p className="ui-state error" role="alert">{(list.error || plan.error || complete.error)?.message}</p>}
    <ul className="prospect-timeline">{list.data?.map(entry => <li key={entry.id}>
      <time dateTime={entry.dueAt}>{entry.dueAt.split('-').reverse().join('/')}</time>
      <p>{entry.reason}</p>
      <span className={`prospect-status ${!entry.doneAt && entry.dueAt < today ? 'overdue-badge' : ''}`}>
        {entry.doneAt ? 'Terminée' : entry.dueAt < today ? 'En retard' : 'Planifiée'}
      </span>
      {!entry.doneAt && user.role === 'account_manager' &&
        <button className="prospects-button neutral" disabled={complete.isPending}
          onClick={() => complete.mutate(entry.id)}>Terminer la relance</button>}
    </li>)}</ul>
  </section>;
}
