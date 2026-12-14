import { useEffect, useState } from 'react';
import { accountsApi } from '../../api/accounts';
import type { AccountPage, AccountStatus, CabinetAccount } from './accountTypes';

export function useDirectory(onExpired: () => void) {
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState<AccountStatus | ''>('');
  const [page, setPage] = useState(1);
  const [revision, setRevision] = useState(0);
  const [result, setResult] = useState<AccountPage | null>(null);
  const [selectedId, setSelectedId] = useState<string>();
  const [pending, setPending] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const request = new AbortController();
    setPending(true);
    setError('');
    accountsApi.list(query, status, page, request.signal).then(data => {
      if (!request.signal.aborted) setResult(data);
    }).catch((failure: unknown) => {
      if (request.signal.aborted) return;
      if (failure instanceof Error && 'status' in failure && failure.status === 401) onExpired();
      setError(failure instanceof Error ? failure.message : 'Le registre est indisponible.');
    }).finally(() => {
      if (!request.signal.aborted) setPending(false);
    });
    return () => request.abort();
  }, [query, status, page, revision, onExpired]);

  const selected = result?.items.find(account => account.id === selectedId);

  function refresh(changed?: CabinetAccount) {
    if (changed) setSelectedId(changed.id);
    setRevision(value => value + 1);
  }

  function filter(nextQuery: string, nextStatus: AccountStatus | '') {
    setPage(1);
    setQuery(nextQuery);
    setStatus(nextStatus);
  }

  return { result, selected, setSelectedId, pending, error, filter, setPage, refresh, status, query };
}
