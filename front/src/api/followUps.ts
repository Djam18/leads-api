import { apiJson, apiRequest, apiWrite } from './http';

export type FollowUp = {
  id: string;
  prospectId: string;
  prospectName: string;
  ownerId: string;
  ownerName: string;
  dueAt: string;
  reason: string;
  doneAt: string | null;
};

export const followUpsApi = {
  overdue(page: number, owner: string, signal: AbortSignal): Promise<{ items: FollowUp[]; hasNext: boolean }> {
    const params = new URLSearchParams({ page: String(page) });
    if (owner) params.set("owner", owner);
    return apiJson(apiRequest(`prospects/follow-ups/overdue?${params}`, { signal }));
  },
  list(id: string, signal?: AbortSignal): Promise<FollowUp[]> {
    return apiJson(apiRequest(`prospects/${id}/follow-ups`, { signal }));
  },
  plan(id: string, fields: { dueAt: string; reason: string }) {
    return apiWrite(`prospects/${id}/follow-ups`, 'POST', fields);
  },
  complete(id: string, entry: string) {
    return apiWrite(`prospects/${id}/follow-ups/${entry}/complete`, 'PATCH');
  },
};
