package tn.esprit.campusfix.maintenance.service;

import tn.esprit.campusfix.maintenance.client.UserClient;
import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.entity.TicketCommentaire;
import tn.esprit.campusfix.maintenance.enums.StatutTicket;
import tn.esprit.campusfix.maintenance.messaging.TicketEventPublisher;
import tn.esprit.campusfix.maintenance.repository.TicketCommentaireRepository;
import tn.esprit.campusfix.maintenance.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketCommentaireRepository commentaireRepository;
    private final UserClient userClient;
    private final TicketEventPublisher eventPublisher;

    public Ticket creerTicket(Ticket ticket) {
        // Vérification User désactivée temporairement (OpenFeign ne propage pas le token JWT)
        // if (ticket.getIdUserCreateur() != null) {
        //     try {
        //         userClient.getUserById(ticket.getIdUserCreateur());
        //     } catch (Exception e) {
        //         throw new RuntimeException("L'utilisateur avec l'ID " + ticket.getIdUserCreateur() + " n'existe pas.");
        //     }
        // }
        ticket.setDateCreation(LocalDateTime.now());
        ticket.setCreatedAt(LocalDateTime.now());
        if (ticket.getStatut() == null) {
            ticket.setStatut(StatutTicket.OUVERT);
        }
        return ticketRepository.save(ticket);
    }

    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    public List<Ticket> getMyTickets(String authorization) {
        final UserClient.CurrentUser currentUser;
        try {
            currentUser = userClient.getCurrentUser(authorization);
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Aucun compte Campus Fix n'est lie a cette session Keycloak.", exception);
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le profil Campus Fix ne peut pas etre consulte actuellement.", exception);
        }
        if (currentUser == null || currentUser.id() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service User a renvoye un profil sans identifiant.");
        }
        return ticketRepository.findByIdUserCreateur(currentUser.id());
    }

    public Ticket getTicketById(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'id : " + id));
    }

    public Ticket affecterTechnicien(Long idTicket, Long idTechnicien) {
        Ticket ticket = getTicketById(idTicket);
        if (ticket.getStatut() == StatutTicket.CLOTURE || ticket.getStatut() == StatutTicket.ANNULE) {
            throw new RuntimeException("Impossible d'affecter un ticket clôturé ou annulé.");
        }
        // Vérification User désactivée temporairement
        // try {
        //     userClient.getUserById(idTechnicien);
        // } catch (Exception e) {
        //     throw new RuntimeException("Le technicien avec l'ID " + idTechnicien + " n'existe pas.");
        // }
        ticket.setIdTechnicienAssigne(idTechnicien);
        ticket.setStatut(StatutTicket.AFFECTE);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);
        eventPublisher.publishTicketAffecte(idTicket, idTechnicien);
        return saved;
    }

    public Ticket validerTicket(Long idTicket) {
        Ticket ticket = getTicketById(idTicket);
        if (ticket.getStatut() == StatutTicket.CLOTURE || ticket.getStatut() == StatutTicket.ANNULE) {
            throw new RuntimeException("Impossible de valider un ticket déjà clôturé ou annulé.");
        }
        ticket.setStatut(StatutTicket.CLOTURE);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);
        eventPublisher.publishTicketCloture(idTicket);
        return saved;
    }

    public TicketCommentaire ajouterCommentaire(Long idTicket, TicketCommentaire commentaire) {
        Ticket ticket = getTicketById(idTicket);
        commentaire.setTicket(ticket);
        commentaire.setCreatedAt(LocalDateTime.now());
        return commentaireRepository.save(commentaire);
    }

    public Ticket modifierTicket(Long id, Ticket ticketDetails) {
        Ticket ticket = getTicketById(id);
        if (ticket.getStatut() == StatutTicket.CLOTURE) {
            throw new RuntimeException("Impossible de modifier un ticket clôturé.");
        }
        ticket.setTitre(ticketDetails.getTitre());
        ticket.setDescription(ticketDetails.getDescription());
        ticket.setPriorite(ticketDetails.getPriorite());
        ticket.setCategorie(ticketDetails.getCategorie());
        ticket.setUpdatedAt(LocalDateTime.now());
        return ticketRepository.save(ticket);
    }

    public void supprimerTicket(Long id) {
        Ticket ticket = getTicketById(id);
        ticketRepository.delete(ticket);
    }
}
