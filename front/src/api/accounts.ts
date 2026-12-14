import type { AccountAction, AccountFields, AccountPage, AccountStatus, CabinetAccount } from '../features/accounts/accountTypes';
import { apiRequest, apiWrite } from './http';

export const accountsApi = {
  async list(query: string, status: AccountStatus | '', page: number, signal: AbortSignal): Promise<AccountPage> {
    const params = new URLSearchParams({ q: query, page: String(page) });
    if (status) params.set('status', status);
    return (await apiRequest(`users?${params}`, { signal })).json();
  },
  async invite(fields: AccountFields & { email: string }): Promise<CabinetAccount> {
    return (await apiWrite('users', 'POST', fields)).json();
  },
  async update(id: string, fields: AccountFields): Promise<CabinetAccount> {
    return (await apiWrite(`users/${id}`, 'PATCH', fields)).json();
  },
  async action(id: string, action: AccountAction): Promise<CabinetAccount> {
    return (await apiWrite(`users/${id}/${action}`, 'POST')).json();
  },
};
