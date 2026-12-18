import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { apiJson, apiRequest, apiWrite, AuthError } from '@/api/http';
import type { paths } from '@/api/openapi';
import { prospectsKey } from '@/api/queryClient';
import { lines } from './prospectTypes';

type Drafts = paths['/prospects/{id}/quotes']['get']['responses'][200]['content']['application/json'];
type Draft = Drafts[number];
type DraftEdit = paths['/prospects/{id}/quotes/{quote}']['patch']['requestBody']['content']['application/json'];

export function QuoteDraftPanel({ id, userId }: { id: string; userId: string }) {
  const path = `prospects/${id}/quotes`;
  const cache = useQueryClient();
  const key = [...prospectsKey, userId, 'quote-drafts', id];
  const drafts = useQuery({ queryKey: key, queryFn: () => apiJson<Drafts>(apiRequest(path)) });
  const refresh = () => cache.invalidateQueries({ queryKey: key });
  const create = useMutation({ mutationFn: () => apiWrite(path, 'POST'), onSuccess: refresh });

  return <section className="prospect-board prospect-sheet" aria-labelledby="quote-drafts-title">
    <header className="prospect-panel-header">
      <h2 id="quote-drafts-title">Brouillons de devis</h2>
      <button type="button" className="prospects-button primary" disabled={create.isPending}
        onClick={() => create.mutate()}>Créer un brouillon</button>
    </header>
    {drafts.isPending && <p className="ui-state pending" role="status">Chargement des brouillons…</p>}
    {drafts.isError && <p className="ui-state error" role="alert">{drafts.error.message} <button className="prospects-button neutral" onClick={() => void drafts.refetch()}>Réessayer</button></p>}
    {create.isError && <p className="ui-state error" role="alert">{create.error.message}</p>}
    {create.isSuccess && <p className="ui-state success" role="status">Brouillon créé.</p>}
    {drafts.data?.length === 0 && <p>Aucun brouillon pour cette fiche.</p>}
    <div className="quote-draft-list">{drafts.data?.map(draft =>
      <DraftEditor key={draft.id} draft={draft} path={path} refresh={refresh} />)}</div>
  </section>;
}

function DraftEditor({ draft, path, refresh }: { draft: Draft; path: string; refresh: () => Promise<void> }) {
  const [local, setLocal] = useState<string>();
  const validity = local ?? draft.validityUntil;
  const save = useMutation({
    mutationFn: () => {
      const edit: DraftEdit = { revision: draft.revision, validityUntil: validity };
      return apiWrite(`${path}/${draft.id}`, 'PATCH', edit);
    },
    onSuccess: async () => { await refresh(); setLocal(undefined); },
    onError: error => error instanceof AuthError && error.status === 409 ? refresh() : undefined,
  });
  const conflict = save.error instanceof AuthError && save.error.status === 409;
  const errorId = `draft-error-${draft.id}`;

  return <form className="note-form quote-draft" onSubmit={event => { event.preventDefault(); save.mutate(); }}>
    <div className="prospect-panel-header"><strong>{draft.number}</strong><span className="prospect-status">Brouillon</span></div>
    <dl className="prospect-facts"><div><dt>Branche</dt><dd>{lines[draft.line]}</dd></div><div><dt>Révision</dt><dd>{draft.revision}</dd></div></dl>
    <label>Valable jusqu’au<input type="date" value={validity} required disabled={save.isPending}
      aria-invalid={save.isError || undefined} aria-describedby={save.isError ? errorId : undefined}
      onChange={event => setLocal(event.target.value)} /></label>
    {save.isError && <div id={errorId} className="ui-state error" role="alert">
      <p>{save.error.message}</p>
      {conflict && <p>Validité du serveur : {draft.validityUntil}. Votre saisie : {validity}.</p>}
    </div>}
    {save.isPending && <p className="ui-state pending" role="status">Enregistrement de la révision…</p>}
    {save.isSuccess && <p className="ui-state success" role="status">Brouillon enregistré.</p>}
    <div className="prospect-form-actions">
      <button className="prospects-button neutral" disabled={save.isPending || conflict || validity === draft.validityUntil}>Enregistrer le brouillon</button>
      {conflict && <button type="button" className="prospects-button neutral"
        onClick={() => { void refresh().then(() => save.reset()); }}>Actualiser la révision</button>}
    </div>
  </form>;
}
