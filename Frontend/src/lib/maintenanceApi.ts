import { apiRequest } from './api';

const TICKETS_BASE = '/maintenance/api/tickets';

export interface BackendTicket {
    idTicket: number;
    titre: string;
    description: string;
    dateCreation: string;
    createdAt: string;
    updatedAt: string | null;
    statut: 'OUVERT' | 'AFFECTE' | 'EN_COURS' | 'RESOLU' | 'CLOTURE' | 'ANNULE';
    priorite: 'FAIBLE' | 'MOYENNE' | 'ELEVEE' | 'URGENTE';
    categorie: 'RESEAU' | 'EQUIPEMENT' | 'ELECTRICITE' | 'PLOMBERIE';
    idUserCreateur: number | null;
    idTechnicienAssigne: number | null;
    idRessourceConcernee: number | null;
    commentaires: BackendCommentaire[] | null;
}

export interface BackendCommentaire {
    idCommentaire: number;
    contenu: string;
    createdAt: string;
    updatedAt: string | null;
    idUserAuteur: number | null;
}

export interface CreateTicketRequest {
    titre: string;
    description: string;
    categorie: BackendTicket['categorie'];
    priorite: BackendTicket['priorite'];
    idUserCreateur: number;
    idRessourceConcernee: number | null;
}

function positiveId(id: number): number {
    if (!Number.isSafeInteger(id) || id <= 0) {
        throw new Error('Un identifiant entier et positif est requis.');
    }
    return id;
}

const ticketPath = (id: number) => `${TICKETS_BASE}/${positiveId(id)}`;

export const maintenanceApi = {
    getAllTickets: (signal?: AbortSignal): Promise<BackendTicket[]> =>
        apiRequest(TICKETS_BASE, { signal }),

    getMyTickets: (signal?: AbortSignal): Promise<BackendTicket[]> =>
        apiRequest(`${TICKETS_BASE}/mine`, { signal }),

    getTicket: (idTicket: number): Promise<BackendTicket> => apiRequest(ticketPath(idTicket)),

    createTicket: (body: CreateTicketRequest): Promise<BackendTicket> =>
        apiRequest(TICKETS_BASE, { method: 'POST', body }),

    affecterTechnicien: (idTicket: number, idTechnicien: number): Promise<BackendTicket> =>
        apiRequest(`${ticketPath(idTicket)}/affecter/${positiveId(idTechnicien)}`, { method: 'PUT' }),

    validerTicket: (idTicket: number): Promise<BackendTicket> =>
        apiRequest(`${ticketPath(idTicket)}/valider`, { method: 'PUT' }),

    ajouterCommentaire: (idTicket: number, contenu: string, idUserAuteur: number): Promise<BackendCommentaire> =>
        apiRequest(`${ticketPath(idTicket)}/commentaires`, {
            method: 'POST', body: { contenu, idUserAuteur: positiveId(idUserAuteur) },
        }),

    supprimerTicket: (idTicket: number): Promise<void> =>
        apiRequest(ticketPath(idTicket), { method: 'DELETE' }),
};
