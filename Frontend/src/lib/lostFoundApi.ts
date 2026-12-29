import { LostClaim, LostItem, LostItemStatus } from '../types/campus';
import { apiRequest } from './api';

export const LOST_CATEGORIES: Record<string, string> = {
  ELECTRONIQUE: 'Électronique', DOCUMENT: 'Document', VETEMENT: 'Vêtement', CLE: 'Clés',
  SAC: 'Sac', BIJOU: 'Bijou', LIVRE: 'Livre', AUTRE: 'Autre',
};

type DeclarationStatut = 'EN_ATTENTE' | 'RESOLU' | 'FERME' | 'ARCHIVE';
interface Declaration {
  id: number; titre: string; description?: string; categorie: string; typeDeclaration: 'PERDU' | 'TROUVE';
  statut: DeclarationStatut; userId: number; salleId?: number; eventId?: number; lieu?: string;
  dateEvenement?: string; imageUrl?: string; nbReclamations: number;
}
interface Reclamation {
  id: number; declarationId: number; userId: number; message?: string;
  statut: 'EN_ATTENTE' | 'ACCEPTEE' | 'REJETEE'; dateReclamation: string;
}
export type LostItemInput = Omit<LostItem, 'id' | 'auteurId' | 'statut'>;

const claimStatus = { EN_ATTENTE: 'En attente', ACCEPTEE: 'Acceptée', REJETEE: 'Rejetée' } as const;

function itemStatus(item: Declaration): LostItemStatus {
  if (item.statut === 'RESOLU') return 'Restitué';
  if (item.statut === 'FERME') return 'Fermé';
  if (item.statut === 'ARCHIVE') return 'Archivé';
  if (item.typeDeclaration === 'PERDU') return 'En recherche';
  return item.nbReclamations > 0 ? 'Réclamé' : 'Disponible';
}

function toStatut(status: LostItemStatus): DeclarationStatut {
  if (status === 'Restitué') return 'RESOLU';
  if (status === 'Fermé') return 'FERME';
  return status === 'Archivé' ? 'ARCHIVE' : 'EN_ATTENTE';
}

const toItem = (item: Declaration): LostItem => ({
  id: String(item.id), titre: item.titre, description: item.description || '',
  categorie: LOST_CATEGORIES[item.categorie] || item.categorie,
  typeDeclaration: item.typeDeclaration === 'PERDU' ? 'Perdu' : 'Trouvé',
  lieu: item.lieu || '', date: item.dateEvenement || '',
  resourceId: item.salleId ? String(item.salleId) : undefined,
  eventId: item.eventId ? String(item.eventId) : undefined,
  image: item.imageUrl, auteurId: String(item.userId), statut: itemStatus(item),
});

const toClaim = (claim: Reclamation): LostClaim => ({
  id: String(claim.id), itemId: String(claim.declarationId), userId: String(claim.userId),
  message: claim.message || '', date: claim.dateReclamation.slice(0, 10), statut: claimStatus[claim.statut],
});

// L'auteur n'est pas envoyé : le service le déduit du jeton.
const toBody = (item: LostItemInput) => ({
  titre: item.titre, description: item.description,
  categorie: Object.keys(LOST_CATEGORIES).find((key) => LOST_CATEGORIES[key] === item.categorie) || 'AUTRE',
  typeDeclaration: item.typeDeclaration === 'Perdu' ? 'PERDU' : 'TROUVE',
  lieu: item.lieu, dateEvenement: item.date || null, imageUrl: item.image,
  salleId: item.resourceId ? Number(item.resourceId) : null,
  eventId: item.eventId ? Number(item.eventId) : null,
});

const api = '/lost-found/api';

/** Un gestionnaire reçoit toutes les réclamations, les autres uniquement les leurs. */
export async function loadLostFound(userId: string, isManager: boolean) {
  const page = await apiRequest<{ content: Declaration[] }>(api + '/declarations?size=200&sort=createdAt,desc');
  const claims = isManager
    ? (await Promise.all(page.content.filter((item) => item.nbReclamations > 0)
        .map((item) => apiRequest<Reclamation[]>(`${api}/declarations/${item.id}/reclamations`)))).flat()
    : /^\d+$/.test(userId) ? await apiRequest<Reclamation[]>(`${api}/users/${userId}/reclamations`) : [];
  return { items: page.content.map(toItem), claims: claims.map(toClaim) };
}

export const createLostItem = (item: LostItemInput) =>
  apiRequest<Declaration>(api + '/declarations', { method: 'POST', body: toBody(item) });

export const updateLostItem = (id: string, item: LostItemInput) =>
  apiRequest<Declaration>(`${api}/declarations/${id}`, { method: 'PUT', body: toBody(item) });

export const updateLostItemStatus = (id: string, status: LostItemStatus) =>
  apiRequest<Declaration>(`${api}/declarations/${id}/statut`, { method: 'PATCH', body: { statut: toStatut(status) } });

export const deleteLostItem = (id: string) =>
  apiRequest<void>(`${api}/declarations/${id}`, { method: 'DELETE' });

export const createLostClaim = (itemId: string, message: string) =>
  apiRequest<Reclamation>(api + '/reclamations', { method: 'POST', body: { declarationId: Number(itemId), message } });

export const processLostClaim = (id: string, accepted: boolean) =>
  apiRequest<Reclamation>(`${api}/reclamations/${id}/statut`, {
    method: 'PATCH', body: { statut: accepted ? 'ACCEPTEE' : 'REJETEE' },
  });
