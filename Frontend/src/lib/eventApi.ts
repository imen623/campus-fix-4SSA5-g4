import { ApiError, apiRequest } from './api';

export type StatutEvenement = 'BROUILLON' | 'PUBLIE' | 'ANNULE' | 'TERMINE';
export type StatutParticipation = 'INSCRIT' | 'ANNULE';

export interface EvenementRequest {
  titre: string;
  description: string | null;
  dateDebut: string;
  dateFin: string;
  salleId: number | null;
  organisateurId: number;
  capaciteMax: number;
}

export interface EvenementResponse extends EvenementRequest {
  id: number;
  statut: StatutEvenement;
}

export interface ParticipationResponse {
  id: number;
  evenementId: number;
  utilisateurId: number;
  dateParticipation: string;
  statut: StatutParticipation;
}

export interface EvenementForm {
  titre: string;
  description: string;
  dateDebut: string;
  dateFin: string;
  salleId: string;
  organisateurId: string;
  capaciteMax: string;
}

export const STATUT_EVENEMENT_LABELS: Record<StatutEvenement, string> = {
  BROUILLON: 'Brouillon',
  PUBLIE: 'Publié',
  ANNULE: 'Annulé',
  TERMINE: 'Terminé',
};

export function parsePositiveInteger(value: string | number, label: string): number {
  const raw = String(value).trim();
  if (!/^[1-9]\d*$/.test(raw) || !Number.isSafeInteger(Number(raw))) {
    throw new Error(`${label} : indiquez un nombre entier positif.`);
  }
  return Number(raw);
}

/** Le champ datetime-local ne donne pas les secondes, le service Event les renvoie. */
const withSeconds = (value: string) => (value.length === 16 ? `${value}:00` : value);

/** Contrôle le formulaire avec les mêmes règles que le service Event. */
export function toEvenementRequest(form: EvenementForm): EvenementRequest {
  const titre = form.titre.trim();
  if (!titre) throw new Error('Le titre est obligatoire.');
  if (!form.dateDebut || !form.dateFin) throw new Error('Les dates de début et de fin sont obligatoires.');
  const dateDebut = withSeconds(form.dateDebut);
  const dateFin = withSeconds(form.dateFin);
  if (dateFin <= dateDebut) throw new Error('La date de fin doit être postérieure à la date de début.');
  return {
    titre,
    description: form.description.trim() || null,
    dateDebut,
    dateFin,
    salleId: form.salleId.trim() ? parsePositiveInteger(form.salleId, 'Salle') : null,
    organisateurId: parsePositiveInteger(form.organisateurId, 'Organisateur'),
    capaciteMax: parsePositiveInteger(form.capaciteMax, 'Capacité maximale'),
  };
}

/** Ajoute au message du service le détail des champs refusés (erreur 400). */
export function eventErrorMessage(error: unknown): string {
  if (!(error instanceof Error)) return 'Une erreur est survenue. Veuillez réessayer.';
  const fields = error instanceof ApiError
    ? (error.details as { errors?: Record<string, string> } | undefined)?.errors
    : undefined;
  return fields && Object.keys(fields).length
    ? `${error.message} : ${Object.values(fields).join(' ; ')}`
    : error.message;
}

const base = '/event/api/events';
const eventPath = (id: number) => `${base}/${parsePositiveInteger(id, 'Événement')}`;

export const eventApi = {
  list: (signal?: AbortSignal) => apiRequest<EvenementResponse[]>(base, { signal }),
  create: (body: EvenementRequest) => apiRequest<EvenementResponse>(base, { method: 'POST', body }),
  update: (id: number, body: EvenementRequest) =>
    apiRequest<EvenementResponse>(eventPath(id), { method: 'PUT', body }),
  remove: (id: number) => apiRequest<void>(eventPath(id), { method: 'DELETE' }),
  publish: (id: number) => apiRequest<EvenementResponse>(`${eventPath(id)}/publish`, { method: 'PATCH' }),
  cancel: (id: number) => apiRequest<EvenementResponse>(`${eventPath(id)}/cancel`, { method: 'PATCH' }),

  listParticipants: (id: number, signal?: AbortSignal) =>
    apiRequest<ParticipationResponse[]>(`${eventPath(id)}/registrations`, { signal }),
  listByUser: (userId: number, signal?: AbortSignal) =>
    apiRequest<ParticipationResponse[]>(
      `${base}/users/${parsePositiveInteger(userId, 'Utilisateur')}/registrations`, { signal }),
  register: (id: number, utilisateurId: number) =>
    apiRequest<ParticipationResponse>(`${eventPath(id)}/registrations`, { method: 'POST', body: { utilisateurId } }),
  unregister: (id: number, userId: number) =>
    apiRequest<void>(`${eventPath(id)}/registrations/${parsePositiveInteger(userId, 'Utilisateur')}`, { method: 'DELETE' }),
};
