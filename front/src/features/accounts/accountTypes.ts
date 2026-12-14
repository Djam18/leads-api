import type { SessionUser } from '@/features/auth/authTypes';

export type Role = SessionUser['role'];
export type AccountStatus = 'ACTIVE' | 'INVITED' | 'LOCKED' | 'DISABLED';
export type AccountAction = 'invite' | 'disable' | 'enable' | 'unlock' | 'reset-password';

export const statusLabels: Record<AccountStatus, string> = {
  ACTIVE: 'Actif',
  INVITED: 'Invitation en attente',
  LOCKED: 'Verrouillé',
  DISABLED: 'Désactivé',
};

export interface CabinetAccount {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  status: AccountStatus;
  delivery: { purpose: 'invite' | 'reset'; state: 'queued' | 'sent' | 'failed' | 'expired' | 'cancelled' } | null;
}

export interface AccountPage {
  items: CabinetAccount[];
  total: number;
  page: number;
  perPage: number;
}

export interface AccountFields {
  fullName: string;
  role: Role;
}
