import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { AuthError } from '@/api/http';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';
import type { SessionUser } from '@/features/auth/authTypes';
import { lines, type Line, type Prospect, type ProspectInput } from './prospectTypes';

function optional(form: FormData, field: string) {
  const val = String(form.get(field) ?? '').trim();
  return val || null;
}

export function ProspectForm({ user, prospect, onCancel, onSaved }: {
  user: SessionUser;
  prospect?: Prospect;
  onCancel?: () => void;
  onSaved?: () => void;
}) {
  const { search } = useLocation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [branch, setBranch] = useState<Line | ''>(prospect?.lineOfInterest ?? '');
  const [includeHealth, setIncludeHealth] = useState(Boolean(prospect?.health));
  const needsOwner = !prospect && user.role !== 'account_manager';
  const owners = useQuery({
    queryKey: [...prospectsKey, user.id, 'owners'],
    queryFn: ({ signal }) => prospectsApi.people('owners', signal),
    enabled: needsOwner,
  });
  const mutation = useMutation({
    mutationFn: (input: ProspectInput) => prospectsApi.save(input, prospect?.id),
    onSuccess: (saved) => {
      queryClient.setQueryData([...prospectsKey, user.id, 'detail', saved.id], saved);
      for (const view of ['list', 'pipeline']) {
        void queryClient.invalidateQueries({ queryKey: [...prospectsKey, user.id, view] });
      }
      if (prospect) void queryClient.invalidateQueries({ queryKey: [...prospectsKey, user.id, 'history', saved.id] });
      if (onSaved) onSaved();
      else void navigate({ pathname: `/prospects/${saved.id}`, search }, { replace: true });
    },
  });
  const duplicate = mutation.error instanceof AuthError && mutation.error.code === 'PROSPECT_DUPLICATE'
    ? mutation.error : null;
  const health = branch === 'health_group' || branch === 'health_individual';

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    if (!branch) return;
    mutation.mutate({
      fullName: String(fields.get('name') ?? ''),
      phone: String(fields.get('phone') ?? ''),
      email: optional(fields, 'email'),
      company: optional(fields, 'company'),
      source: optional(fields, 'source'),
      lineOfInterest: branch,
      ownerId: needsOwner ? optional(fields, 'owner') : null,
      health: health && includeHealth ? {
        numberOfBeneficiaries: Number(fields.get('beneficiaries')),
        numberOfDependants: Number(fields.get('dependants')),
      } : null,
      duplicateReason: duplicate && fields.get('confirm-duplicate') === 'on' ? optional(fields, 'duplicate-reason') : null,
      version: prospect?.version ?? null,
    });
  }

  return (
    <form className="prospect-form" aria-busy={mutation.isPending} onSubmit={submit}>
      <fieldset disabled={mutation.isPending} className="prospect-fields" onChange={() => { if (mutation.isError) mutation.reset(); }}>
        <legend>Coordonnées et besoin</legend>
        <label>Nom complet<input name="name" defaultValue={prospect?.fullName} maxLength={120} required /></label>
        <label>Téléphone<input name="phone" type="tel" defaultValue={prospect?.phone} maxLength={40} placeholder="+229 01 00 00 00 00" required /></label>
        <label>Adresse e-mail<input name="email" type="email" defaultValue={prospect?.email ?? ''} maxLength={254} /></label>
        <label>Entreprise<input name="company" defaultValue={prospect?.company ?? ''} maxLength={120} /></label>
        <label>Branche<select name="line" value={branch} onChange={event => setBranch(event.target.value as Line | '')} required>
          <option value="" disabled>Choisir une branche</option>
          {Object.entries(lines).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
        </select></label>
        <label>Source<input name="source" defaultValue={prospect?.source ?? ''} placeholder="Appel, recommandation…" maxLength={100} /></label>
        {needsOwner && <label>Gestionnaire<select name="owner" defaultValue="" required>
          <option value="" disabled>{owners.isPending ? 'Chargement des gestionnaires…' : 'Choisir un gestionnaire'}</option>
          {owners.data?.map(owner => <option key={owner.id} value={owner.id}>{owner.fullName}</option>)}
        </select></label>}
        {needsOwner && owners.isError && <p role="alert">Impossible de charger les gestionnaires. <button type="button" className="prospects-button neutral" onClick={() => void owners.refetch()}>Réessayer</button></p>}
      </fieldset>
      {health && <fieldset className="prospect-fields" disabled={mutation.isPending} onChange={() => { if (mutation.isError) mutation.reset(); }}>
        <legend>Effectifs à couvrir</legend>
        <label className="prospect-check wide"><input type="checkbox" checked={includeHealth} onChange={event => setIncludeHealth(event.target.checked)} /> Renseigner les effectifs</label>
        {includeHealth && <>
          <label>Bénéficiaires<input name="beneficiaries" type="number" min={1} max={2147483647} defaultValue={prospect?.health?.numberOfBeneficiaries ?? 1} required /></label>
          <label>Ayants droit<input name="dependants" type="number" min={0} max={2147483647} defaultValue={prospect?.health?.numberOfDependants ?? 0} required /></label>
        </>}
      </fieldset>}
      {duplicate ? (
        <fieldset className="prospect-duplicate" disabled={mutation.isPending}>
          <legend>Coordonnées déjà utilisées</legend>
          <p role="alert">{duplicate.message}</p>
          {!!duplicate.matches?.length && <ul>{duplicate.matches.map(match => (
            <li key={match.id}><Link to={{ pathname: `/prospects/${match.id}`, search }}>{match.fullName}</Link></li>
          ))}</ul>}
          <label>Motif de la dérogation<textarea name="duplicate-reason" maxLength={300} rows={2} required /></label>
          <label className="prospect-check"><input type="checkbox" name="confirm-duplicate" required /> Je confirme la dérogation</label>
        </fieldset>
      ) : mutation.error && <p className="form-error" role="alert">{mutation.error.message}</p>}
      <div className="prospect-form-actions">
        {onCancel ? <button type="button" className="prospects-button neutral" onClick={onCancel}>Annuler</button>
          : <Link className="prospects-button neutral" to={{ pathname: '/prospects', search }}>Annuler</Link>}
        <button className="prospects-button primary" disabled={mutation.isPending || (needsOwner && !owners.data?.length)}>
          {mutation.isPending ? 'Enregistrement…' : 'Enregistrer le prospect'}
        </button>
      </div>
    </form>
  );
}
