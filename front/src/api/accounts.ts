import type { AccountAction, AccountFields, AccountPage, AccountStatus, CabinetAccount } from '@/features/accounts/accountTypes';
import { apiJson, apiRequest, apiWrite } from './http';

export const accountsApi = {
  async list(query: string, status: AccountStatus | '', page: number, signal: AbortSignal): Promise<AccountPage> {
    const params = new URLSearchParams({ q: query, page: String(page) });
    if (status) params.set('status', status);
    return apiJson(apiRequest(`users?${params}`, { signal }));
  },
  async invite(fields: AccountFields & { email: string }): Promise<CabinetAccount> {
    return apiJson(apiWrite('users', 'POST', fields));
  },
  async update(id: string, fields: AccountFields): Promise<CabinetAccount> {
    return apiJson(apiWrite(`users/${id}`, 'PATCH', fields));
  },
  async action(id: string, action: AccountAction): Promise<CabinetAccount> {
    return apiJson(apiWrite(`users/${id}/${action}`, 'POST'));
  },
};
