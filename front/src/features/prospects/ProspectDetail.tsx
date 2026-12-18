import { QuoteDraftPanel } from './QuoteDraftPanel';
import { FollowUpPanel } from './FollowUpPanel';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Archive, ChevronLeft, PencilLine } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';
import { ProspectForm } from './ProspectForm';
import { lines, statuses, type Prospect } from './prospectTypes';

const actions: Record<string, string> = {
  'prospect.create': 'Fiche créée',
  'prospect.update': 'Coordonnées ou besoin mis à jour',
  'prospect.assign': 'Attribution modifiée',
  'prospect.archive': 'Fiche archivée',
  'prospect.note': 'Note ajoutée',
  'prospect.status': 'Statut mis à jour',
};
const formatter = new Intl.DateTimeFormat('fr-BJ', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'Africa/Porto-Novo',
});

export function ProspectDetail({ user, id }: { user: SessionUser; id: string }) {
  const { search, state } = useLocation();
  const key = [...prospectsKey, user.id];
  const record = useQuery({
    queryKey: [...key, 'detail', id],
    // Let the prospect request finish and populate the cache across React’s development remount.
    queryFn: () => prospectsApi.detail(id),
  });
  const timeline = useQuery({
    queryKey: [...key, 'history', id],
    queryFn: () => prospectsApi.history(id),
    enabled: record.isSuccess,
  });
  const [editing, setEditing] = useState(false);
  const cache = useQueryClient();
  const addNote = useMutation({
    mutationFn: (data: { note: string; confirmed?: boolean }) => prospectsApi.note(id, data.note, data.confirmed),
    onSuccess: () => cache.invalidateQueries({ queryKey: [...key, 'history', id] }),
  });
  const [note, setNote] = useState('');
  const [confirmed, setConfirmed] = useState(false);

  const health = record.data?.lineOfInterest === 'health_individual' || record.data?.lineOfInterest === 'health_group';

  function submitNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    addNote.mutate({ note, confirmed: health ? confirmed : undefined }, {
      onSuccess: () => { setNote(''); setConfirmed(false); },
    });
  }

  return (
    <>
      <Link className="prospect-back" to={{ pathname: '/prospects', search }}><ChevronLeft aria-hidden="true" size={18} /> Registre des prospects</Link>
      {typeof state?.overdueSearch === 'string' && <Link className="prospect-back" to={{ pathname: '/prospects/relances', search: state.overdueSearch }}>Retour aux retards</Link>}
      {record.isPending && <p role="status">Chargement de la fiche…</p>}
      {record.isError && <div className="prospect-empty" role="alert">{record.error.message} <button className="prospects-button neutral" onClick={() => void record.refetch()}>Réessayer</button></div>}
      {record.data && <>
        <header className="prospects-heading prospect-detail-heading">
          <div><h1>{record.data.fullName}</h1><p>{lines[record.data.lineOfInterest]} <span className="prospect-status">{statuses[record.data.status] ?? record.data.status}</span></p></div>
          {!editing && <button className="prospects-button neutral" onClick={() => setEditing(true)}><PencilLine aria-hidden="true" size={17} /> Modifier la fiche</button>}
        </header>
        <div className="prospect-detail-grid">
          <section className="prospect-board prospect-sheet" aria-labelledby="contact-title">
            <h2 id="contact-title">{editing ? 'Modifier le prospect' : 'Informations du contact'}</h2>
            {editing ? <ProspectForm key={id} user={user} prospect={record.data} onCancel={() => setEditing(false)} onSaved={() => setEditing(false)} /> : <>
              <dl className="prospect-facts">
                <div><dt>Téléphone</dt><dd><a href={`tel:${record.data.phone}`}>{record.data.phone}</a></dd></div>
                <div><dt>Adresse e-mail</dt><dd>{record.data.email ? <a href={`mailto:${record.data.email}`}>{record.data.email}</a> : '—'}</dd></div>
                <div><dt>Entreprise</dt><dd>{record.data.company ?? '—'}</dd></div>
                <div><dt>Source</dt><dd>{record.data.source ?? '—'}</dd></div>
                <div><dt>Gestionnaire</dt><dd>{record.data.ownerName}</dd></div>
                {record.data.health && <>
                  <div><dt>Bénéficiaires</dt><dd>{record.data.health.numberOfBeneficiaries}</dd></div>
                  <div><dt>Ayants droit</dt><dd>{record.data.health.numberOfDependants}</dd></div>
                </>}
              </dl>
              <ProspectActions user={user} record={record.data} />
            </>}
          </section>
          <section className="prospect-board prospect-sheet" aria-labelledby="history-title">
            <h2 id="history-title">Historique</h2>
            <form className="note-form" onSubmit={submitNote}>
              <label>Ajouter une note<textarea value={note} onChange={event => setNote(event.target.value)} required maxLength={1500} rows={3} /></label>
              {health && <label className="prospect-check"><input type="checkbox" checked={confirmed} onChange={event => setConfirmed(event.target.checked)} required /> Cette note ne contient aucune donnée médicale.</label>}
              {addNote.isError && <p role="alert" className="form-error">{addNote.error.message}</p>}
              {addNote.isSuccess && <p role="status">Note ajoutée.</p>}
              <button className="prospects-button primary" disabled={addNote.isPending}>Enregistrer la note</button>
            </form>
            {timeline.isPending && <p role="status">Chargement de l’historique…</p>}
            {timeline.isError && <p role="alert">{timeline.error.message}</p>}
            {timeline.data?.length === 0 && <p>Aucun événement dans l’historique.</p>}
            {timeline.data && <ol className="prospect-timeline">{timeline.data.map((event, index) => (
              <li key={`${event.at}-${event.type}-${index}`}>
                <p><strong>{actions[event.type] ?? event.type}</strong></p>
                <time dateTime={event.at}>{formatter.format(new Date(event.at))}</time>
                {event.actor && <span className="timeline-author">{event.actor}</span>}
                {event.note && <p className="timeline-note">{event.note}</p>}
              </li>
            ))}</ol>}
          </section>
          <FollowUpPanel user={user} id={id} />
          <QuoteDraftPanel userId={user.id} id={id} />
        </div>
      </>}
    </>
  );
}

function ProspectActions({ user, record }: { user: SessionUser; record: Prospect }) {
  const [mode, setMode] = useState<'assign' | 'archive'>();
  const cache = useQueryClient();
  const { search } = useLocation();
  const navigate = useNavigate();
  const key = [...prospectsKey, user.id];
  const owners = useQuery({
    queryKey: [...key, 'owners'], queryFn: ({ signal }) => prospectsApi.people('owners', signal), enabled: mode === 'assign',
  });
  const assistants = useQuery({
    queryKey: [...key, 'assistants'], queryFn: ({ signal }) => prospectsApi.people('assistants', signal), enabled: mode === 'assign',
  });
  const mutation = useMutation({
    mutationFn: async ({ owner, assistant }: { owner: string; assistant: string }) => {
      if (mode === 'archive') await prospectsApi.archive(record.id, record.version);
      else await prospectsApi.assign(record.id, owner, assistant || null, record.version);
    },
    onSuccess: () => {
      void cache.invalidateQueries({ queryKey: key });
      if (mode === 'archive') void navigate({ pathname: '/prospects', search }, { replace: true });
      else setMode(undefined);
    },
  });

  if (user.role !== 'admin' && user.role !== 'sales_manager') return null;

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    mutation.mutate({ owner: String(values.get('owner') ?? ''), assistant: String(values.get('assistant') ?? '') });
  }

  function choose(next?: 'assign' | 'archive') { mutation.reset(); setMode(next); }

  return mode ? <form className="prospect-inline-action" onSubmit={submit}>
    <h3>{mode === 'assign' ? 'Attribuer le dossier' : 'Archiver ce prospect'}</h3>
    {mode === 'archive' ? <p>La fiche de {record.fullName} disparaîtra du registre actif.</p> : <>
      <label>Gestionnaire<select name="owner" defaultValue={record.ownerId} key={owners.isSuccess ? record.ownerId : 'loading'} required>
        {owners.data?.map(owner => <option key={owner.id} value={owner.id}>{owner.fullName}</option>)}
      </select></label>
      <label>Assistant affecté<select name="assistant" defaultValue={record.assistantId ?? ''} key={assistants.isSuccess ? record.assistantId ?? 'none' : 'loading'}>
        <option value="">Aucun assistant</option>
        {assistants.data?.map(person => <option key={person.id} value={person.id}>{person.fullName}</option>)}
      </select></label>
      {(owners.isError || assistants.isError) && <p role="alert">Les comptes disponibles n’ont pas pu être chargés.</p>}
    </>}
    {mutation.isError && <p className="form-error" role="alert">{mutation.error.message}</p>}
    <div className="prospect-form-actions">
      <button type="button" className="prospects-button neutral" disabled={mutation.isPending} onClick={() => choose()}>Annuler</button>
      <button className={`prospects-button ${mode === 'archive' ? 'danger' : 'primary'}`}
        disabled={mutation.isPending || (mode === 'assign' && (!owners.data?.length || !assistants.data))}>
        {mode === 'archive' ? 'Confirmer l’archivage' : 'Enregistrer l’attribution'}
      </button>
    </div>
  </form> : <div className="prospect-form-actions">
    <button className="prospects-button neutral" onClick={() => choose('assign')}>Attribuer le dossier</button>
    {user.role === 'admin' && <button className="prospects-button neutral danger-text" onClick={() => choose('archive')}><Archive size={16} aria-hidden="true" /> Archiver</button>}
  </div>;
}
