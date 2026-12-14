import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowDownToLine } from 'lucide-react';
import { prospectsApi } from '@/api/prospects';
import { prospectsKey } from '@/api/queryClient';

export function ProspectExportControl({ userId }: { userId: string }) {
  const cache = useQueryClient();
  const key = [...prospectsKey, userId, 'export'];
  const latest = useQuery({
    queryKey: key,
    queryFn: ({ signal }) => prospectsApi.latestExport(signal),
    refetchInterval: query => {
      const job = query.state.data?.job;
      if (job?.state === 'queued' || job?.state === 'running') return 2000;
      return job?.expiresAt ? Math.max(30_000, Date.parse(job.expiresAt) - Date.now() + 1000) : false;
    },
  });
  const start = useMutation({
    mutationFn: prospectsApi.requestExport,
    onMutate: () => cache.cancelQueries({ queryKey: key }),
    onSuccess: job => cache.setQueryData(key, { job }),
  });
  const job = latest.data?.job;
  const preparing = start.isPending || job?.state === 'queued' || job?.state === 'running';

  return (
    <div className="prospect-export">
      <div className="prospect-form-actions">
        {job?.state === 'ready' && !start.isPending &&
          <a className="prospects-button neutral" href={`/api/v1/prospects/exports/${job.id}/file`}>
            <ArrowDownToLine size={16} aria-hidden="true" /> Télécharger le CSV
          </a>}
        <button className="prospects-button neutral" disabled={preparing || latest.isPending} onClick={() => start.mutate()}>
          {job?.state === 'ready' ? 'Nouveau CSV' : job?.state === 'failed' ? 'Relancer l’export' : 'Exporter en CSV'}
        </button>
      </div>
      {preparing && <p className="prospect-export-status" role="status">Préparation du CSV en arrière-plan…</p>}
      {job?.state === 'ready' && !preparing && <p className="prospect-export-status" role="status">Export prêt, disponible une heure.</p>}
      {start.isError && <p className="form-error" role="alert">{start.error.message}</p>}
      {latest.isError && <p className="form-error" role="alert">Impossible de lire l’état de l’export. <button className="prospects-button neutral" onClick={() => void latest.refetch()}>Actualiser l’état</button></p>}
      {job?.state === 'failed' && !preparing &&
        <p className="form-error" role="alert">{job.failureCode === 'too_large' ? 'Le CSV dépasse la taille maximale de 8 Mio.' : 'Le CSV n’a pas pu être préparé.'}</p>}
    </div>
  );
}
