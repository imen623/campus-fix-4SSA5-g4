import { apiBlob, apiRequest } from './api';

export interface GreenPage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface EquipmentProfile {
  id: string;
  categorie: string;
  seuilNormalKwhParHeure: number;
}

export interface EquipmentProfileInput {
  categorie: string;
  seuilNormalKwhParHeure: number;
}

export interface ConsumptionLine {
  evenementId: number;
  evenementTitre: string;
  reservationId: number;
  equipementId: number;
  equipementNom: string;
  categorie: string;
  salleIds: number[];
  debut: string;
  fin: string;
  dureeHeures: number;
  consommationSimuleeKwh: number;
  seuilNormalKwh: number;
  depassement: boolean;
}

export interface DailyReportSummary {
  id: string;
  date: string;
  importeLe: string;
  importePar: string;
  origineDonnees: string;
  nombreLignes: number;
  totalConsommationKwh: number;
  totalSeuilKwh: number;
  nbAlertes: number;
}

export interface DailyReport extends Omit<DailyReportSummary, 'nombreLignes'> {
  lignes: ConsumptionLine[];
}

export type AlertStatus = 'OUVERTE' | 'TRAITEE';

export interface EcologicalAlert {
  id: string;
  bilanId: string;
  date: string;
  evenementId: number;
  reservationId: number;
  equipementId: number;
  equipementNom: string;
  consommationSimuleeKwh: number;
  seuilNormalKwh: number;
  depassementKwh: number;
  statut: AlertStatus;
  commentaire: string | null;
  creeLe: string;
  traiteeLe: string | null;
  traiteePar: string | null;
}

const base = '/greencampus/api';
function query(values: Record<string, string | number | undefined>) {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== '') params.set(key, String(value));
  });
  return params.size ? `?${params.toString()}` : '';
}

export const greenCampusApi = {
  reports(filters: { dateDebut?: string; dateFin?: string; page?: number; size?: number }, signal?: AbortSignal) {
    return apiRequest<GreenPage<DailyReportSummary>>(`${base}/bilans-journaliers${query(filters)}`, { signal });
  },
  report(date: string, signal?: AbortSignal) {
    return apiRequest<DailyReport>(`${base}/bilans-journaliers/${encodeURIComponent(date)}`, { signal });
  },
  lines(date: string, filters: { evenementId?: number; salleId?: number; equipementId?: number; page?: number; size?: number }, signal?: AbortSignal) {
    return apiRequest<GreenPage<ConsumptionLine>>(`${base}/bilans-journaliers/${encodeURIComponent(date)}/lignes${query(filters)}`, { signal });
  },
  csv(date: string) {
    return apiBlob(`${base}/bilans-journaliers/csv${query({ date })}`, { headers: { Accept: 'text/csv' } });
  },
  importCsv(file: File, date: string) {
    const body = new FormData();
    body.append('file', file, file.name);
    body.append('date', date);
    return apiRequest<DailyReport>(`${base}/bilans-journaliers/import`, { method: 'POST', body });
  },
  alerts(filters: { date?: string; statut?: AlertStatus; page?: number; size?: number }, signal?: AbortSignal) {
    return apiRequest<GreenPage<EcologicalAlert>>(`${base}/alertes${query(filters)}`, { signal });
  },
  treatAlert(id: string, commentaire: string) {
    return apiRequest<EcologicalAlert>(`${base}/alertes/${encodeURIComponent(id)}/traiter`, {
      method: 'PATCH', body: { commentaire: commentaire.trim() || null },
    });
  },
  profiles(signal?: AbortSignal) {
    return apiRequest<EquipmentProfile[]>(`${base}/profils-equipements`, { signal });
  },
  profile(category: string, signal?: AbortSignal) {
    return apiRequest<EquipmentProfile>(`${base}/profils-equipements/${encodeURIComponent(category)}`, { signal });
  },
  createProfile(body: EquipmentProfileInput) {
    return apiRequest<EquipmentProfile>(`${base}/profils-equipements`, { method: 'POST', body });
  },
  updateProfile(category: string, body: EquipmentProfileInput) {
    return apiRequest<EquipmentProfile>(`${base}/profils-equipements/${encodeURIComponent(category)}`, { method: 'PUT', body });
  },
  deleteProfile(category: string) {
    return apiRequest<void>(`${base}/profils-equipements/${encodeURIComponent(category)}`, { method: 'DELETE' });
  },
};

