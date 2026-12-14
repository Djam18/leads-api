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
  list(id: string, signal: AbortSignal): Promise<FollowUp[]> {
    return apiJson(apiRequest(`prospects/${id}/follow-ups`, { signal }));
  },
  plan(id: string, fields: { dueAt: string; reason: string }) {
    return apiWrite(`prospects/${id}/follow-ups`, 'POST', fields);
  },
  complete(id: string, entry: string) {
    return apiWrite(`prospects/${id}/follow-ups/${entry}/complete`, 'PATCH');
  },
};
