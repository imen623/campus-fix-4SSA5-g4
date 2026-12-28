import { getAccessToken } from './auth';

const API_BASE = '/backend/maintenance';

async function authHeaders(): Promise<HeadersInit> {
    const token = await getAccessToken();
    return {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
    };
}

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
    commentaires: BackendCommentaire[];
}

export interface BackendCommentaire {
    idCommentaireT: number;
    contenu: string;
    createdAt: string;
    updatedAt: string | null;
    idUserAuteur: number | null;
}

export const maintenanceApi = {
    async getAllTickets(): Promise<BackendTicket[]> {
        const res = await fetch(`${API_BASE}/api/tickets`, { headers: await authHeaders() });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
        return res.json();
    },

    async createTicket(payload: Partial<BackendTicket>): Promise<BackendTicket> {
        const res = await fetch(`${API_BASE}/api/tickets`, {
            method: 'POST',
            headers: await authHeaders(),
            body: JSON.stringify(payload),
        });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
        return res.json();
    },

    async affecterTechnicien(idTicket: number, idTechnicien: number): Promise<BackendTicket> {
        const res = await fetch(`${API_BASE}/api/tickets/${idTicket}/affecter/${idTechnicien}`, {
            method: 'PUT',
            headers: await authHeaders(),
        });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
        return res.json();
    },

    async validerTicket(idTicket: number): Promise<BackendTicket> {
        const res = await fetch(`${API_BASE}/api/tickets/${idTicket}/valider`, {
            method: 'PUT',
            headers: await authHeaders(),
        });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
        return res.json();
    },

    async ajouterCommentaire(idTicket: number, contenu: string): Promise<BackendCommentaire> {
        const res = await fetch(`${API_BASE}/api/tickets/${idTicket}/commentaires`, {
            method: 'POST',
            headers: await authHeaders(),
            body: JSON.stringify({ contenu }),
        });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
        return res.json();
    },

    async supprimerTicket(idTicket: number): Promise<void> {
        const res = await fetch(`${API_BASE}/api/tickets/${idTicket}`, {
            method: 'DELETE',
            headers: await authHeaders(),
        });
        if (!res.ok) throw new Error(`Erreur ${res.status}`);
    },
};