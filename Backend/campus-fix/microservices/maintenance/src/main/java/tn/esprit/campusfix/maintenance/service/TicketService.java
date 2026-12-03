package tn.esprit.campusfix.maintenance.service;

import tn.esprit.campusfix.maintenance.client.UserClient;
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
    private final UserClient userClient; // Client Feign pour appeler le User Service

    // ==========================================
    // CRÉATION D'UN TICKET
    // ==========================================
    public Ticket creerTicket(Ticket ticket) {
        // On vérifie que l'utilisateur existe via le User Service
        if (ticket.getIdUserCreateur() != null) {
            try {
                // Appel Feign vers le User Service (chemin corrigé : /users/{id})
                userClient.getUserById(ticket.getIdUserCreateur());
            } catch (Exception e) {
                throw new RuntimeException("L'utilisateur avec l'ID " + ticket.getIdUserCreateur() + " n'existe pas.");
            }
        }
        return ticketRepository.save(ticket);
    }

    // ==========================================
    // LECTURE DES TICKETS
    // ==========================================
    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    public Ticket getTicketById(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'id : " + id));
    }

    // ==========================================
    // AFFECTATION D'UN TECHNICIEN
    // ==========================================
    public Ticket affecterTechnicien(Long idTicket, Long idTechnicien) {
        Ticket ticket = getTicketById(idTicket);

        if (ticket.getStatut() == StatutTicket.CLOTURE || ticket.getStatut() == StatutTicket.ANNULE) {
            throw new RuntimeException("Impossible d'affecter un ticket clôturé ou annulé.");
        }

        // Vérification que le technicien existe via Feign
        try {
            userClient.getUserById(idTechnicien);
        } catch (Exception e) {
            throw new RuntimeException("Le technicien avec l'ID " + idTechnicien + " n'existe pas.");
        }

        ticket.setIdTechnicienAssigne(idTechnicien);
        ticket.setStatut(StatutTicket.AFFECTE);
        return ticketRepository.save(ticket);
    }

    // ==========================================
    // AJOUT DE COMMENTAIRE
    // ==========================================
    public TicketCommentaire ajouterCommentaire(Long idTicket, TicketCommentaire commentaire) {
        Ticket ticket = getTicketById(idTicket);
        commentaire.setTicket(ticket);
        return commentaireRepository.save(commentaire);
    }

    // ==========================================
    // MODIFICATION D'UN TICKET
    // ==========================================
    public Ticket modifierTicket(Long id, Ticket ticketDetails) {
        Ticket ticket = getTicketById(id);

        if (ticket.getStatut() == StatutTicket.CLOTURE) {
            throw new RuntimeException("Impossible de modifier un ticket clôturé.");
        }

        ticket.setTitre(ticketDetails.getTitre());
        ticket.setDescription(ticketDetails.getDescription());
        ticket.setPriorite(ticketDetails.getPriorite());
        ticket.setCategorie(ticketDetails.getCategorie());

        return ticketRepository.save(ticket);
    }
}