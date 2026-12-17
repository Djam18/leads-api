import type { Line, Person, Prospect, ProspectEvent, ProspectInput, ProspectPage } from '@/features/prospects/prospectTypes';
import { apiJson, apiRequest, apiWrite } from './http';

export type ProspectExport = {
  id: string;
  state: 'queued' | 'running' | 'ready' | 'failed';
  requestedAt: string;
  expiresAt: string | null;
  failureCode: string | null;
};

export const prospectsApi = {
  latestExport(signal: AbortSignal): Promise<{ job: ProspectExport | null }> {
    return apiJson(apiRequest('prospects/exports/latest', { signal }));
  },
  requestExport(): Promise<ProspectExport> {
    return apiJson(apiWrite('prospects/exports', 'POST'));
  },
  async list(query: string, line: Line | '', page: number, signal: AbortSignal, status = ''): Promise<ProspectPage> {
    const parameters = new URLSearchParams({ q: query, page: String(page) });
    if (status) parameters.set('status', status);
    if (line) parameters.set('line', line);
    return apiJson(apiRequest(`prospects?${parameters}`, { signal }));
  },
  transition(id: string, stage: string, version: number): Promise<Prospect> {
    return apiJson(apiWrite(`prospects/${id}/status`, 'PATCH', { stage, version }));
  },
  async detail(id: string, signal?: AbortSignal): Promise<Prospect> {
    return apiJson(apiRequest(`prospects/${id}`, { signal }));
  },
  async history(id: string, signal?: AbortSignal): Promise<ProspectEvent[]> {
    return apiJson(apiRequest(`prospects/${id}/history`, { signal }));
  },
  async people(kind: 'owners' | 'assistants', signal: AbortSignal): Promise<Person[]> {
    return apiJson(apiRequest(`prospects/${kind}`, { signal }));
  },
  async save(input: ProspectInput, id?: string): Promise<Prospect> {
    return apiJson(apiWrite(id ? `prospects/${id}` : 'prospects', id ? 'PATCH' : 'POST', input));
  },
  async note(id: string, note: string, noMedicalData?: boolean) {
    await apiWrite(`prospects/${id}/notes`, 'POST', { note, noMedicalData });
  },
  async assign(id: string, ownerId: string, assistantId: string | null, version: number) {
    await apiWrite(`prospects/${id}/assignment`, 'PATCH', { ownerId, assistantId, version });
  },
  async archive(id: string, version: number) {
    await apiWrite(`prospects/${id}?version=${version}`, 'DELETE');
  },
};
