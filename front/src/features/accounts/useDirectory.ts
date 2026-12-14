import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { accountsApi } from '../../api/accounts';
import { AuthError } from '../../api/http';
import { accountsKey } from '../../api/queryClient';
import { statusLabels, type AccountStatus, type CabinetAccount } from './accountTypes';

function readStatus(value: string | null): AccountStatus | '' {
  return value && Object.hasOwn(statusLabels, value) ? value as AccountStatus : '';
}

function readPage(value: string | null): number {
  const page = Number(value);
  return Number.isInteger(page) && page > 0 && page <= 2147483647 ? page : 1;
}

export function useDirectory(actorId: string, onExpired: () => void) {
  const [params, setParams] = useSearchParams();
  const cache = useQueryClient();
  const query = (params.get('q') ?? '').trim().slice(0, 254);
  const status = readStatus(params.get('statut'));
  const page = readPage(params.get('page'));
  const [selectedId, setSelectedId] = useState<string>();
  const request = useQuery({
    queryKey: [...accountsKey, actorId, query, status, page],
    queryFn: ({ signal }) => accountsApi.list(query, status, page, signal),
    placeholderData: (previous, previousQuery) => {
      const key = previousQuery?.queryKey;
      return key?.[1] === actorId && key[2] === query && key[3] === status ? previous : undefined;
    },
  });

  const result = request.data;
  const selected = request.isError ? undefined : result?.items.find(account => account.id === selectedId);
  const lastPage = result && !request.isPlaceholderData ? Math.max(1, Math.ceil(result.total / result.perPage)) : null;
  const error = request.error;

  useEffect(() => {
    if (error instanceof AuthError && (error.status === 401 || error.status === 403)) onExpired();
  }, [error, onExpired]);

  useEffect(() => {
    if (lastPage === null || page <= lastPage) return;
    const next = new URLSearchParams(params);
    if (lastPage === 1) next.delete('page');
    else next.set('page', String(lastPage));
    setParams(next, { replace: true });
  }, [lastPage, page, params, setParams]);

  function refresh(changed?: CabinetAccount, showCreated = false) {
    if (changed) setSelectedId(changed.id);
    if (showCreated && changed) {
      setParams(new URLSearchParams({ q: changed.email }));
    }
    void cache.invalidateQueries({ queryKey: [...accountsKey, actorId] });
  }

  function filter(nextQuery: string, nextStatus: AccountStatus | '') {
    const next = new URLSearchParams(params);
    if (nextQuery) next.set('q', nextQuery);
    else next.delete('q');
    if (nextStatus) next.set('statut', nextStatus);
    else next.delete('statut');
    next.delete('page');
    setSelectedId(undefined);
    if (params.toString() !== next.toString()) setParams(next);
    else void request.refetch();
  }

  function setPage(nextPage: number) {
    const next = new URLSearchParams(params);
    if (nextPage === 1) next.delete('page');
    else next.set('page', String(nextPage));
    setSelectedId(undefined);
    setParams(next);
  }

  return { result, selected, setSelectedId, request, filter, setPage, refresh, status, query };
}
