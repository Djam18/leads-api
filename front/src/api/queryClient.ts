import { QueryClient } from '@tanstack/react-query';
import { AuthError } from './http';

export const sessionKey = ['session'] as const;
export const prospectsKey = ['prospects'] as const;
export const accountsKey = ['accounts'] as const;

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 15_000,
      retry: (failures, error) => failures < 1 && (
        !(error instanceof AuthError) || error.status === 0 || error.status >= 500
      ),
    },
  },
});
