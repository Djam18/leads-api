export const lines = {
  motor: 'Automobile',
  health_individual: 'Santé individuelle',
  health_group: 'Santé collective',
  home: 'Habitation',
  business: 'Multirisque professionnelle',
  transit: 'Transport',
  liability: 'Responsabilité civile',
} as const;
export type Line = keyof typeof lines;
export const statuses: Record<string, string> = {
  new: 'Nouveau', contacted: 'Contacté', qualified: 'Qualifié', quoted: 'Devis transmis', won: 'Gagné', lost: 'Perdu',
};
export type Health = { numberOfBeneficiaries: number; numberOfDependants: number };
export interface Prospect {
  id: string;
  ownerId: string;
  ownerName: string;
  assistantId: string | null;
  fullName: string;
  phone: string;
  email: string | null;
  company: string | null;
  lineOfInterest: Line;
  status: string;
  source: string | null;
  health: Health | null;
  duplicateOverride: boolean;
  version: number;
  updatedAt: string;
}
export interface ProspectInput {
  fullName: string;
  phone: string;
  email: string | null;
  company: string | null;
  lineOfInterest: Line;
  source: string | null;
  ownerId: string | null;
  health: Health | null;
  duplicateReason: string | null;
  version: number | null;
}
export interface ProspectPage {
  items: Prospect[];
  total: number;
  page: number;
  perPage: number;
}
export interface ProspectEvent { type: string; actor: string | null; note: string | null; at: string }
export interface Person { id: string; fullName: string }
