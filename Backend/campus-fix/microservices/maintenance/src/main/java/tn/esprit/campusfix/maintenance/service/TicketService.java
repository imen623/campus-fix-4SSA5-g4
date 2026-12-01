package tn.esprit.campusfix.maintenance.service;

import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.entity.TicketCommentaire;
import tn.esprit.campusfix.maintenance.enums.StatutTicket;
import tn.esprit.campusfix.maintenance.repository.TicketCommentaireRepository;
import tn.esprit.campusfix.maintenance.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository ticketRepository;
    private final TicketCommentaireRepository commentaireRepository;

    // Créer un ticket
    public Ticket creerTicket(Ticket ticket) {
        return ticketRepository.save(ticket);
    }

    // Lister tous les tickets
    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    // Voir un ticket par ID
    public Ticket getTicketById(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'id : " + id));
    }

    // Affecter un technicien
    public Ticket affecterTechnicien(Long idTicket, Long idTechnicien) {
        Ticket ticket = getTicketById(idTicket);
        if (ticket.getStatut() == StatutTicket.CLOTURE || ticket.getStatut() == StatutTicket.ANNULE) {
            throw new RuntimeException("Impossible d'affecter un ticket clôturé ou annulé.");
        }
        ticket.setIdTechnicienAssigne(idTechnicien);
        ticket.setStatut(StatutTicket.AFFECTE);
        return ticketRepository.save(ticket);
    }

    // Ajouter un commentaire
    public TicketCommentaire ajouterCommentaire(Long idTicket, TicketCommentaire commentaire) {
        Ticket ticket = getTicketById(idTicket);
        commentaire.setTicket(ticket);
        return commentaireRepository.save(commentaire);
    }
}