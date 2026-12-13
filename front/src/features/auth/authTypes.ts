export const roleLabels = {
  admin: 'Administration',
  sales_manager: 'Responsable commercial',
  account_manager: 'Gestionnaire de portefeuille',
  assistant: 'Assistant',
} as const;

export interface SessionUser {
  id: string;
  email: string;
  fullName: string;
  role: keyof typeof roleLabels;
}

export interface Credentials {
  email: string;
  password: string;
}
