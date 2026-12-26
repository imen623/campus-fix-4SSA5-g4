import { apiRequest } from './api';

export type CategorieFormation = 'SOFT_SKILLS' | 'OUTILS' | 'LANGUES';
export type NiveauFormation = 'DEBUTANT' | 'INTERMEDIAIRE' | 'AVANCE';
export type StatutFormation = 'ACTIVE' | 'ARCHIVEE';
export type ModeSession = 'PRESENTIEL' | 'EN_LIGNE';
export type StatutSession = 'PLANIFIEE' | 'OUVERTE' | 'COMPLETE' | 'EN_COURS' | 'TERMINEE' | 'ANNULEE';
export type StatutInscription = 'EN_ATTENTE' | 'CONFIRMEE' | 'ANNULEE' | 'LISTE_ATTENTE';
export type StatutPresence = 'PRESENT' | 'ABSENT' | 'RETARD' | 'EXCUSE';

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first?: boolean;
  last?: boolean;
}

export interface FormationRequest {
  titre: string;
  description: string | null;
  categorie: CategorieFormation;
  niveau: NiveauFormation;
  dureeHeures: number;
  statut?: StatutFormation;
}

export interface FormationResponse {
  id: number;
  titre: string;
  description: string | null;
  categorie: CategorieFormation;
  niveau: NiveauFormation;
  dureeHeures: number;
  statut: StatutFormation;
  createdAt?: string | null;
  updatedAt?: string | null;
}

export interface SessionRequest {
  formationId: number;
  dateDebut: string;
  dateFin: string;
  heureDebut: string;
  heureFin: string;
  formateurId: number;
  formateurNom?: string;
  salleId: number;
  eventId: number | null;
  mode: ModeSession;
  capaciteMax: number;
  statut?: StatutSession;
}

export interface SessionResponse {
  id: number;
  formationId: number;
  formationTitre: string;
  dateDebut: string;
  dateFin: string;
  heureDebut: string;
  heureFin: string;
  formateurId: number;
  formateurNom: string;
  salleId: number;
  eventId: number | null;
  mode: ModeSession;
  capaciteMax: number;
  nbInscrits: number;
  statut: StatutSession;
}

export interface SessionStatsResponse {
  sessionId: number;
  capaciteMax: number;
  nbInscrits: number;
  nbListeAttente: number;
  tauxRemplissage: number;
  totalPresences: number;
  nbPresents: number;
  nbRetards: number;
  nbAbsents: number;
  nbExcuses: number;
  tauxPresence: number;
}

export interface InscriptionRequest {
  sessionId: number;
  userId: number;
}

export interface InscriptionResponse {
  id: number;
  sessionId: number;
  userId: number;
  dateInscription: string;
  statut: StatutInscription;
}

export interface PresenceRequest {
  inscriptionId: number;
  dateSeance: string;
  statut: StatutPresence;
  remarque: string | null;
}

export interface PresenceUpdateRequest {
  dateSeance?: string;
  statut: StatutPresence;
  remarque: string | null;
}

export interface PresenceResponse {
  id: number;
  inscriptionId: number;
  sessionId: number;
  userId: number;
  dateSeance: string;
  statut: StatutPresence;
  remarque: string | null;
}

export const CATEGORIE_LABELS: Record<CategorieFormation, string> = {
  SOFT_SKILLS: 'Soft skills',
  OUTILS: 'Outils',
  LANGUES: 'Langues',
};

export const NIVEAU_LABELS: Record<NiveauFormation, string> = {
  DEBUTANT: 'Débutant',
  INTERMEDIAIRE: 'Intermédiaire',
  AVANCE: 'Avancé',
};

export const STATUT_FORMATION_LABELS: Record<StatutFormation, string> = {
  ACTIVE: 'Active',
  ARCHIVEE: 'Archivée',
};

export const MODE_SESSION_LABELS: Record<ModeSession, string> = {
  PRESENTIEL: 'Présentiel',
  EN_LIGNE: 'En ligne',
};

export const STATUT_SESSION_LABELS: Record<StatutSession, string> = {
  PLANIFIEE: 'Planifiée',
  OUVERTE: 'Ouverte',
  COMPLETE: 'Complète',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée',
};

export const STATUT_INSCRIPTION_LABELS: Record<StatutInscription, string> = {
  EN_ATTENTE: 'En attente',
  CONFIRMEE: 'Confirmée',
  ANNULEE: 'Annulée',
  LISTE_ATTENTE: 'Liste d’attente',
};

export const STATUT_PRESENCE_LABELS: Record<StatutPresence, string> = {
  PRESENT: 'Présent',
  ABSENT: 'Absent',
  RETARD: 'Retard',
  EXCUSE: 'Excusé',
};

export function parsePositiveId(value: string | number, label: string): number {
  const raw = String(value).trim();
  if (!/^[1-9]\d*$/.test(raw) || !Number.isSafeInteger(Number(raw))) {
    throw new Error(`${label} : indiquez un identifiant entier positif.`);
  }
  return Number(raw);
}

function buildQuery(values: Record<string, string | number | undefined>): string {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== '') params.set(key, String(value));
  });
  return params.size ? `?${params.toString()}` : '';
}

const base = '/training-workshop/api';

export const trainingApi = {
  // Formations
  listFormations: (
    filters: {
      categorie?: CategorieFormation | '';
      niveau?: NiveauFormation | '';
      statut?: StatutFormation | '';
      page?: number;
      size?: number;
      sort?: string;
    } = {},
    signal?: AbortSignal,
  ) => apiRequest<PageResponse<FormationResponse>>(`${base}/formations${buildQuery(filters)}`, { signal }),
  getFormation: (id: number, signal?: AbortSignal) =>
    apiRequest<FormationResponse>(`${base}/formations/${parsePositiveId(id, 'Formation')}`, { signal }),
  createFormation: (body: FormationRequest) =>
    apiRequest<FormationResponse>(`${base}/formations`, { method: 'POST', body }),
  updateFormation: (id: number, body: FormationRequest) =>
    apiRequest<FormationResponse>(`${base}/formations/${parsePositiveId(id, 'Formation')}`, { method: 'PUT', body }),
  deleteFormation: (id: number) =>
    apiRequest<void>(`${base}/formations/${parsePositiveId(id, 'Formation')}`, { method: 'DELETE' }),

  // Sessions
  listSessions: (signal?: AbortSignal) =>
    apiRequest<SessionResponse[]>(`${base}/sessions`, { signal }),
  getSession: (id: number, signal?: AbortSignal) =>
    apiRequest<SessionResponse>(`${base}/sessions/${parsePositiveId(id, 'Session')}`, { signal }),
  listSessionsByFormation: (formationId: number, signal?: AbortSignal) =>
    apiRequest<SessionResponse[]>(`${base}/formations/${parsePositiveId(formationId, 'Formation')}/sessions`, { signal }),
  createSession: (body: SessionRequest) =>
    apiRequest<SessionResponse>(`${base}/sessions`, { method: 'POST', body }),
  updateSession: (id: number, body: SessionRequest) =>
    apiRequest<SessionResponse>(`${base}/sessions/${parsePositiveId(id, 'Session')}`, { method: 'PUT', body }),
  deleteSession: (id: number) =>
    apiRequest<void>(`${base}/sessions/${parsePositiveId(id, 'Session')}`, { method: 'DELETE' }),
  updateSessionStatut: (id: number, statut: StatutSession) =>
    apiRequest<SessionResponse>(`${base}/sessions/${parsePositiveId(id, 'Session')}/statut`, {
      method: 'PATCH',
      body: { statut },
    }),
  getSessionStats: (id: number, signal?: AbortSignal) =>
    apiRequest<SessionStatsResponse>(`${base}/sessions/${parsePositiveId(id, 'Session')}/stats`, { signal }),

  // Inscriptions
  listInscriptionsBySession: (sessionId: number, signal?: AbortSignal) =>
    apiRequest<InscriptionResponse[]>(`${base}/sessions/${parsePositiveId(sessionId, 'Session')}/inscriptions`, { signal }),
  listInscriptionsByUser: (userId: number, signal?: AbortSignal) =>
    apiRequest<InscriptionResponse[]>(`${base}/users/${parsePositiveId(userId, 'Utilisateur')}/inscriptions`, { signal }),
  getInscription: (id: number, signal?: AbortSignal) =>
    apiRequest<InscriptionResponse>(`${base}/inscriptions/${parsePositiveId(id, 'Inscription')}`, { signal }),
  createInscription: (body: InscriptionRequest) =>
    apiRequest<InscriptionResponse>(`${base}/inscriptions`, { method: 'POST', body }),
  cancelInscription: (id: number) =>
    apiRequest<void>(`${base}/inscriptions/${parsePositiveId(id, 'Inscription')}`, { method: 'DELETE' }),

  // Présences
  listPresencesBySession: (sessionId: number, signal?: AbortSignal) =>
    apiRequest<PresenceResponse[]>(`${base}/sessions/${parsePositiveId(sessionId, 'Session')}/presences`, { signal }),
  listPresencesByInscription: (inscriptionId: number, signal?: AbortSignal) =>
    apiRequest<PresenceResponse[]>(`${base}/inscriptions/${parsePositiveId(inscriptionId, 'Inscription')}/presences`, { signal }),
  getPresence: (id: number, signal?: AbortSignal) =>
    apiRequest<PresenceResponse>(`${base}/presences/${parsePositiveId(id, 'Présence')}`, { signal }),
  createPresence: (body: PresenceRequest) =>
    apiRequest<PresenceResponse>(`${base}/presences`, { method: 'POST', body }),
  updatePresence: (id: number, body: PresenceUpdateRequest) =>
    apiRequest<PresenceResponse>(`${base}/presences/${parsePositiveId(id, 'Présence')}`, { method: 'PUT', body }),
  deletePresence: (id: number) =>
    apiRequest<void>(`${base}/presences/${parsePositiveId(id, 'Présence')}`, { method: 'DELETE' }),
};
