import type { BackendCommentaire, BackendTicket } from './maintenanceApi';
import type { Ticket, TicketComment, TicketStatus, TicketPriority, TicketCategory } from '../types/campus';

const STATUT_MAP: Record<BackendTicket['statut'], TicketStatus> = {
    OUVERT: 'Ouvert',
    AFFECTE: 'Affecté',
    EN_COURS: 'En cours',
    RESOLU: 'Résolu',
    CLOTURE: 'Fermé',
    ANNULE: 'Annulé',
};

const PRIORITE_MAP: Record<BackendTicket['priorite'], TicketPriority> = {
    FAIBLE: 'Faible',
    MOYENNE: 'Moyenne',
    ELEVEE: 'Élevée',
    URGENTE: 'Urgente',
};

const CATEGORIE_MAP: Record<BackendTicket['categorie'], TicketCategory> = {
    RESEAU: 'Réseau',
    EQUIPEMENT: 'Équipement',
    ELECTRICITE: 'Électricité',
    PLOMBERIE: 'Plomberie',
};

export function ticketReference(id: number | string): string {
    return `TKT-${id}`;
}

export function toFrontendComment(comment: BackendCommentaire): TicketComment {
    return {
        id: String(comment.idCommentaire),
        auteurId: comment.idUserAuteur == null ? '' : String(comment.idUserAuteur),
        contenu: comment.contenu,
        date: comment.createdAt?.replace('T', ' ').slice(0, 16) || '',
    };
}

export function toFrontendTicket(bt: BackendTicket): Ticket {
    return {
        id: String(bt.idTicket),
        reference: ticketReference(bt.idTicket),
        titre: bt.titre,
        description: bt.description,
        categorie: CATEGORIE_MAP[bt.categorie] || 'Équipement',
        priorite: PRIORITE_MAP[bt.priorite] || 'Moyenne',
        statut: STATUT_MAP[bt.statut] || 'Ouvert',
        resourceId: bt.idRessourceConcernee == null ? '' : String(bt.idRessourceConcernee),
        createurId: bt.idUserCreateur == null ? '' : String(bt.idUserCreateur),
        technicienId: bt.idTechnicienAssigne == null ? undefined : String(bt.idTechnicienAssigne),
        dateCreation: (bt.dateCreation || bt.createdAt)?.split('T')[0] || '',
        commentaires: (bt.commentaires || []).map(toFrontendComment),
    };
}
