import type { User, UserStatus } from '../types/campus';
import { apiRequest } from './api';

export type BackendUserRole = 'ETUDIANT' | 'TECHNICIEN' | 'RESPONSABLE_MAINTENANCE' | 'RESPONSABLE_EVENEMENT' | 'GESTIONNAIRE_PARKING' | 'GESTIONNAIRE_OBJETS_TROUVES' | 'ADMIN';

export type BackendUserStatus = 'ACTIF' | 'INACTIF' | 'SUSPENDU';

export interface BackendProfil {
  id?: number;
  telephone: string | null;
  numeroEtudiant: string | null;
  departement: string | null;
  niveau: string | null;
}

export interface BackendUser {
  id: number;
  keycloakId: string | null;
  username: string;
  email: string;
  prenom: string;
  nom: string;
  role: BackendUserRole;
  statut: BackendUserStatus;
  profil: BackendProfil | null;
}

export interface UserRequest {
  keycloakId: string | null;
  username: string;
  email: string;
  prenom: string;
  nom: string;
  role: BackendUserRole;
  statut: BackendUserStatus;
  profil: Omit<BackendProfil, 'id'> | null;
}

export interface TechnicianSummary {
  id: number;
  prenom: string;
  nom: string;
  email: string;
}

const STATUS_LABELS: Record<BackendUserStatus, UserStatus> = {
  ACTIF: 'Actif',
  INACTIF: 'Inactif',
  SUSPENDU: 'Suspendu',
};

export function toUserView(dto: BackendUser): User {
  return {
    id: String(dto.id),
    keycloakId: dto.keycloakId ?? undefined,
    username: dto.username,
    email: dto.email,
    prenom: dto.prenom,
    nom: dto.nom,
    role: dto.role,
    statut: STATUS_LABELS[dto.statut],
    telephone: dto.profil?.telephone ?? '',
    departement: dto.profil?.departement ?? '',
    numeroEtudiant: dto.profil?.numeroEtudiant ?? undefined,
    niveau: dto.profil?.niveau ?? undefined,
    profil: dto.profil,
  };
}

function userPath(id: number | string): string {
  const value = String(id).trim();
  if (!/^[1-9]\d*$/.test(value) || !Number.isSafeInteger(Number(value))) {
    throw new Error('Un identifiant utilisateur entier et positif est requis.');
  }
  return '/user/users/' + value;
}

export const getCurrentUser = (): Promise<BackendUser> => apiRequest('/user/users/me');
export const listUsers = (): Promise<BackendUser[]> => apiRequest('/user/users');
export const listTechnicians = (signal?: AbortSignal): Promise<TechnicianSummary[]> =>
  apiRequest('/user/users/techniciens', { signal });
export const getUser = (id: number | string): Promise<BackendUser> => apiRequest(userPath(id));
export const createUser = (body: UserRequest): Promise<BackendUser> =>
  apiRequest('/user/users', { method: 'POST', body });
export const updateUser = (id: number | string, body: UserRequest): Promise<BackendUser> =>
  apiRequest(userPath(id), { method: 'PUT', body });
export const deleteUser = (id: number | string): Promise<void> =>
  apiRequest(userPath(id), { method: 'DELETE' });
