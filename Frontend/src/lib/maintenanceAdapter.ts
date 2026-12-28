import type { BackendTicket } from './maintenanceApi';
import type { Ticket, TicketStatus, TicketPriority, TicketCategory } from '../types/campus';

const STATUT_MAP: Record<string, TicketStatus> = {
    OUVERT: 'Ouvert',
    AFFECTE: 'Affecté',
    EN_COURS: 'En cours',
    RESOLU: 'Résolu',
    CLOTURE: 'Fermé',
    ANNULE: 'Fermé',
};

const PRIORITE_MAP: Record<string, TicketPriority> = {
    FAIBLE: 'Faible',
    MOYENNE: 'Moyenne',
    ELEVEE: 'Élevée',
    URGENTE: 'Urgente',
};

const CATEGORIE_MAP: Record<string, TicketCategory> = {
    RESEAU: 'Réseau',
    EQUIPEMENT: 'Équipement',
    ELECTRICITE: 'Électricité',
    PLOMBERIE: 'Plomberie',
};

export function toFrontendTicket(bt: BackendTicket): Ticket {
    return {
        id: String(bt.idTicket),
        reference: `TKT-${bt.idTicket}`,
        titre: bt.titre,
        description: bt.description,
        categorie: CATEGORIE_MAP[bt.categorie] || 'Équipement',
        priorite: PRIORITE_MAP[bt.priorite] || 'Moyenne',
        statut: STATUT_MAP[bt.statut] || 'Ouvert',
        resourceId: bt.idRessourceConcernee ? String(bt.idRessourceConcernee) : '',
        createurId: bt.idUserCreateur ? String(bt.idUserCreateur) : '',
        technicienId: bt.idTechnicienAssigne ? String(bt.idTechnicienAssigne) : undefined,
        dateCreation: bt.dateCreation?.split('T')[0] || '',
        commentaires: (bt.commentaires || []).map((c) => ({
            id: String(c.idCommentaireT),
            auteurId: c.idUserAuteur ? String(c.idUserAuteur) : '',
            contenu: c.contenu,
            date: c.createdAt?.replace('T', ' ').slice(0, 16) || '',
        })),
    };
}