import { apiRequest } from './api';

export type InterventionStatus = 'PLANIFIEE' | 'EN_COURS' | 'TERMINEE' | 'ANNULEE';
export type InspectionResult = 'CONFORME' | 'NON_CONFORME' | 'A_VERIFIER';
export interface InterventionBody {
  datePlanifiee: string; dateDebut: string | null; dateFin: string | null; statut: InterventionStatus;
  description: string; signalementId: number; equipementId: number; demandeurId: number; technicienAffecteId: number | null;
}
export interface ApiIntervention extends InterventionBody {
  id: number; dateCreation?: string; dateMiseAJour?: string; createurKeycloakId?: string | null;
}
export interface InspectionBody { dateInspection: string; description: string; resultat: InspectionResult; intervention: { id: number } }
export interface ApiInspection extends Omit<InspectionBody, 'intervention'> {
  id: number; intervention: ApiIntervention; dateCreation?: string; dateMiseAJour?: string;
}
export interface RapportBody {
  travauxEffectues: string; resultat: string; remarques: string | null; intervention: { id: number };
}
export interface ApiRapport extends Omit<RapportBody, 'intervention'> { id: number; dateRapport: string; intervention: ApiIntervention }
export interface ApiElement { id: number; description: string; dateCreation?: string; dateMiseAJour?: string }
export interface ApiCode extends ApiElement { valeur: string }
export interface ElementInspectionBody {
  valeur: string; conformite: boolean; remarque: string | null;
  inspection: { id: number }; element: { id: number }; code: { id: number };
}
export interface ApiElementInspection extends Omit<ElementInspectionBody, 'inspection' | 'element' | 'code'> {
  id: number; inspection: ApiInspection; element: ApiElement; code: ApiCode;
}
export interface InterventionResources {
  interventions: ApiIntervention; inspections: ApiInspection; rapports: ApiRapport;
  'elements-inspection': ApiElementInspection; elements: ApiElement; codes: ApiCode;
}
export interface InterventionBodies {
  interventions: InterventionBody; inspections: InspectionBody; rapports: RapportBody;
  'elements-inspection': ElementInspectionBody; elements: { description: string }; codes: { valeur: string; description: string };
}
export type InterventionResource = keyof InterventionResources;
export type InterventionEntity = InterventionResources[InterventionResource];
export interface TechnicianInfo { id: number; nom: string; prenom: string; email: string }
export interface Rappel { interventionId: number; description: string; signalementId: number; datePlanifiee: string }
export interface MesRappels { technicienId: number; dateConsultation: string; enRetard: Rappel[]; aujourdhui: Rappel[] }
const base = '/intervention/api';
export const interventionApi = {
  list: <K extends InterventionResource>(resource: K, signal?: AbortSignal) =>
    apiRequest<InterventionResources[K][]>(`${base}/${resource}`, { signal }),
  get: <K extends InterventionResource>(resource: K, id: number) =>
    apiRequest<InterventionResources[K]>(`${base}/${resource}/${id}`),
  create: <K extends InterventionResource>(resource: K, body: InterventionBodies[K]) =>
    apiRequest<InterventionResources[K]>(`${base}/${resource}`, { method: 'POST', body }),
  update: <K extends InterventionResource>(resource: K, id: number, body: InterventionBodies[K]) =>
    apiRequest<InterventionResources[K]>(`${base}/${resource}/${id}`, { method: 'PUT', body }),
  remove: (resource: InterventionResource, id: number) =>
    apiRequest<void>(`${base}/${resource}/${id}`, { method: 'DELETE' }),
  byTechnician: (id: number, signal?: AbortSignal) =>
    apiRequest<ApiIntervention[]>(`${base}/interventions/technicien/${id}`, { signal }),
  bySignalement: (id: number, signal?: AbortSignal) =>
    apiRequest<ApiIntervention[]>(`${base}/interventions/signalement/${id}`, { signal }),
  technician: (id: number) => apiRequest<TechnicianInfo>(`${base}/interventions/${id}/technicien`),
  reminders: (signal?: AbortSignal) => apiRequest<MesRappels>(`${base}/interventions/mes-rappels`, { signal }),
  status: (id: number, statut: InterventionStatus) =>
    apiRequest<ApiIntervention>(`${base}/interventions/${id}/status?statut=${statut}`, { method: 'PATCH' }),
  takeCharge: (id: number, technicienId: number) =>
    apiRequest<ApiIntervention>(`${base}/interventions/${id}/prise-en-charge?technicienId=${technicienId}`, { method: 'PATCH' }),
};
