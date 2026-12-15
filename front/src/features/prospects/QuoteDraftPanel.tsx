import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiJson, apiRequest, apiWrite } from '@/api/http';
import { prospectsKey } from '@/api/queryClient';

type Draft = { id: string; number: string; revision: number; validityUntil: string };

export function QuoteDraftPanel({ id, userId }: { id: string; userId: string }) {
  const path = `prospects/${id}/quotes`;
  const cache = useQueryClient();
  const key = [...prospectsKey, userId, 'quote-drafts', id];
  const drafts = useQuery({
    queryKey: key,
    queryFn: ({ signal }) => apiJson<Draft[]>(apiRequest(path, { signal })),
  });
  const refresh = () => cache.invalidateQueries({ queryKey: key });
  const create = useMutation({ mutationFn: () => apiWrite(path, 'POST'), onSuccess: refresh });
  const update = useMutation({
    mutationFn: ({ draft, validityUntil }: { draft: Draft; validityUntil: string }) =>
      apiWrite(`${path}/${draft.id}`, 'PATCH', { revision: draft.revision, validityUntil }),
    onSuccess: refresh,
  });

  return <section className="prospect-board prospect-sheet" aria-labelledby="quote-drafts-title">
    <h2 id="quote-drafts-title">Brouillons de devis</h2>
    <button type="button" className="prospects-button primary" disabled={create.isPending}
      onClick={() => create.mutate()}>Créer un brouillon</button>
    {drafts.isPending && <p role="status">Chargement des brouillons…</p>}
    {(drafts.error || create.error || update.error) && <p role="alert">{(drafts.error || create.error || update.error)?.message}</p>}
    {update.isError && <button type="button" onClick={() => { update.reset(); void refresh(); }}>Actualiser les brouillons</button>}
    {drafts.data?.length === 0 && <p>Aucun brouillon pour cette fiche.</p>}
    {drafts.data?.map(draft => <form key={`${draft.id}-${draft.revision}`} className="note-form" onSubmit={event => {
      event.preventDefault();
      const data = new FormData(event.currentTarget);
      update.mutate({ draft, validityUntil: String(data.get('validity')) });
    }}>
      <strong>{draft.number}</strong>
      <label>Valable jusqu’au<input type="date" name="validity" defaultValue={draft.validityUntil} required /></label>
      <button className="prospects-button neutral" disabled={update.isPending}>Enregistrer la validité</button>
    </form>)}
  </section>;
}
