export const roleLabels = {
  admin: 'Administration',
  sales_manager: 'Responsable commercial',
  account_manager: 'Gestionnaire de portefeuille',
  assistant: 'Assistant',
} as const;

export interface AuthSession {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: {
    id: string;
    email: string;
    fullName: string;
    role: keyof typeof roleLabels;
  };
}

export interface Credentials {
  email: string;
  password: string;
}
