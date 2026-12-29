import { ApiError, apiRequest } from './api';

export type RessourceType = 'SALLE' | 'EQUIPEMENT';
export type RessourceStatus = 'ACTIVE' | 'EN_MAINTENANCE' | 'INACTIVE';
export type ReservationStatus = 'EN_ATTENTE' | 'CONFIRMEE' | 'REFUSEE' | 'ANNULEE';

export interface RessourceRequest {
  nom: string;
  type: RessourceType;
  categorie: string;
  description: string | null;
  localisation: string;
  capacite: number | null;
  codeInventaire: string | null;
  statut: RessourceStatus;
}

export interface RessourceResponse extends RessourceRequest {
  id: number;
}

export interface RessourceForm {
  nom: string;
  type: RessourceType;
  categorie: string;
  description: string;
  localisation: string;
  capacite: string;
  codeInventaire: string;
  statut: RessourceStatus;
}

export interface ReservationRequest {
  dateDebut: string;
  dateFin: string;
  motif: string;
  userId?: number;
  eventId: number | null;
  ressourceIds: number[];
}

export interface ReservationResponse {
  id: number;
  dateDebut: string;
  dateFin: string;
  motif: string;
  statut: ReservationStatus;
  dateCreation: string;
  userId: number;
  mine?: boolean;
  eventId: number | null;
  ressources: RessourceResponse[];
}

export interface ReservationForm {
  dateDebut: string;
  dateFin: string;
  motif: string;
  userId: string;
  eventId: string;
  ressourceIds: number[];
}

export const RESSOURCE_TYPE_LABELS: Record<RessourceType, string> = {
  SALLE: 'Salle',
  EQUIPEMENT: 'Équipement',
};

export const RESSOURCE_STATUS_LABELS: Record<RessourceStatus, string> = {
  ACTIVE: 'Active',
  EN_MAINTENANCE: 'En maintenance',
  INACTIVE: 'Inactive',
};

export const RESERVATION_STATUS_LABELS: Record<ReservationStatus, string> = {
  EN_ATTENTE: 'En attente',
  CONFIRMEE: 'Confirmée',
  REFUSEE: 'Refusée',
  ANNULEE: 'Annulée',
};

export const withSeconds = (value: string): string => {
  const trimmed = value.trim().replace(' ', 'T');
  return trimmed.length === 16 ? `${trimmed}:00` : trimmed;
};

export function parsePositiveInteger(value: string | number, label: string): number {
  const raw = String(value).trim();
  if (!/^[1-9]\d*$/.test(raw) || !Number.isSafeInteger(Number(raw))) {
    throw new Error(`${label} : indiquez un nombre entier strictement positif.`);
  }
  return Number(raw);
}

export function toRessourceRequest(form: RessourceForm): RessourceRequest {
  const nom = form.nom.trim();
  const categorie = form.categorie.trim();
  const localisation = form.localisation.trim();

  if (!nom) throw new Error('Le nom de la ressource est obligatoire.');
  if (!categorie) throw new Error('La catégorie est obligatoire.');
  if (!localisation) throw new Error('La localisation est obligatoire.');

  return {
    nom,
    type: form.type,
    categorie,
    description: form.description.trim() || null,
    localisation,
    capacite: form.capacite.trim() ? parsePositiveInteger(form.capacite, 'Capacité') : null,
    codeInventaire: form.codeInventaire.trim() || null,
    statut: form.statut || 'ACTIVE',
  };
}

export function toReservationRequest(form: ReservationForm): ReservationRequest {
  if (!form.ressourceIds.length) {
    throw new Error('Veuillez sélectionner au moins une ressource.');
  }
  const motif = form.motif.trim();
  if (!motif) throw new Error('Le motif de la réservation est obligatoire.');
  if (!form.dateDebut || !form.dateFin) {
    throw new Error('Les dates de début et de fin sont obligatoires.');
  }

  const dateDebut = withSeconds(form.dateDebut);
  const dateFin = withSeconds(form.dateFin);
  if (dateFin <= dateDebut) {
    throw new Error('La date de début doit être strictement antérieure à la date de fin.');
  }

  return {
    dateDebut,
    dateFin,
    motif,
    userId: form.userId ? parsePositiveInteger(form.userId, 'Utilisateur') : undefined,
    eventId: form.eventId.trim() ? parsePositiveInteger(form.eventId, 'Événement') : null,
    ressourceIds: Array.from(new Set(form.ressourceIds)),
  };
}

export function roomResourceErrorMessage(error: unknown): string {
  if (!(error instanceof Error)) return 'Une erreur est survenue. Veuillez réessayer.';
  const details = error instanceof ApiError
    ? (error.details as { validationErrors?: Record<string, string>; errors?: Record<string, string> } | undefined)
    : undefined;
  const fields = details?.validationErrors ?? details?.errors;
  return fields && Object.keys(fields).length
    ? `${error.message} : ${Object.values(fields).join(' ; ')}`
    : error.message;
}

const ressourcesBase = '/room-resource/api/ressources';
const reservationsBase = '/room-resource/api/reservations';

const ressourcePath = (id: number) => `${ressourcesBase}/${parsePositiveInteger(id, 'Ressource')}`;
const reservationPath = (id: number) => `${reservationsBase}/${parsePositiveInteger(id, 'Réservation')}`;

function buildQuery(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      search.set(key, String(value));
    }
  }
  const qs = search.toString();
  return qs ? `?${qs}` : '';
}

export const roomResourceApi = {
  listRessources: (
    filters?: { type?: RessourceType; categorie?: string; localisation?: string; statut?: RessourceStatus },
    signal?: AbortSignal,
  ) => apiRequest<RessourceResponse[]>(`${ressourcesBase}${buildQuery(filters ?? {})}`, { signal }),

  getRessource: (id: number, signal?: AbortSignal) =>
    apiRequest<RessourceResponse>(ressourcePath(id), { signal }),

  createRessource: (body: RessourceRequest) =>
    apiRequest<RessourceResponse>(ressourcesBase, { method: 'POST', body }),

  updateRessource: (id: number, body: RessourceRequest) =>
    apiRequest<RessourceResponse>(ressourcePath(id), { method: 'PUT', body }),

  deleteRessource: (id: number) =>
    apiRequest<void>(ressourcePath(id), { method: 'DELETE' }),

  updateRessourceStatus: (id: number, statut: RessourceStatus) =>
    apiRequest<RessourceResponse>(`${ressourcePath(id)}/statut${buildQuery({ statut })}`, { method: 'PATCH' }),

  listAvailableRessources: (debut: string, fin: string, signal?: AbortSignal) => {
    const start = withSeconds(debut);
    const end = withSeconds(fin);
    if (!start || !end || end <= start) {
      return Promise.reject(new Error('La date de début doit être strictement antérieure à la date de fin.'));
    }
    return apiRequest<RessourceResponse[]>(
      `${ressourcesBase}/disponibilite${buildQuery({ debut: start, fin: end })}`,
      { signal },
    );
  },

  listReservations: (
    filters?: { userId?: number; eventId?: number; statut?: ReservationStatus },
    signal?: AbortSignal,
  ) => apiRequest<ReservationResponse[]>(`${reservationsBase}${buildQuery(filters ?? {})}`, { signal }),

  getReservation: (id: number, signal?: AbortSignal) =>
    apiRequest<ReservationResponse>(reservationPath(id), { signal }),

  listMyReservations: (signal?: AbortSignal) =>
    apiRequest<ReservationResponse[]>(`${reservationsBase}/mine`, { signal }),
  listReservationsByUser: (userId: number, signal?: AbortSignal) =>
    apiRequest<ReservationResponse[]>(`${reservationsBase}/user/${parsePositiveInteger(userId, 'Utilisateur')}`, { signal }),

  createReservation: (body: ReservationRequest) =>
    apiRequest<ReservationResponse>(reservationsBase, { method: 'POST', body }),

  updateReservationStatus: (id: number, statut: ReservationStatus) =>
    apiRequest<ReservationResponse>(`${reservationPath(id)}/statut`, { method: 'PATCH', body: { statut } }),

  cancelReservation: (id: number) =>
    apiRequest<void>(reservationPath(id), { method: 'DELETE' }),

  checkAvailability: (ressourceId: number, debut: string, fin: string, signal?: AbortSignal) =>
    apiRequest<boolean>(
      `${reservationsBase}/disponibilite${buildQuery({
        ressourceId: parsePositiveInteger(ressourceId, 'Ressource'),
        debut: withSeconds(debut),
        fin: withSeconds(fin),
      })}`,
      { signal },
    ),
};
