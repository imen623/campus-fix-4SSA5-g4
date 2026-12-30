package tn.esprit.campusfix.maintenance.controller;

import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.entity.TicketCommentaire;
import tn.esprit.campusfix.maintenance.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ETUDIANT', 'RESPONSABLE_MAINTENANCE', 'ADMIN')")
    public ResponseEntity<Ticket> creer(@RequestBody Ticket ticket) {
        return ResponseEntity.ok(ticketService.creerTicket(ticket));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RESPONSABLE_MAINTENANCE', 'ADMIN', 'TECHNICIEN')")
    public ResponseEntity<List<Ticket>> listerTous() {
        return ResponseEntity.ok(ticketService.getAllTickets());
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ETUDIANT', 'RESPONSABLE_MAINTENANCE', 'ADMIN', 'TECHNICIEN')")
    public ResponseEntity<List<Ticket>> listerMesTickets(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ResponseEntity.ok(ticketService.getMyTickets(authorization));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ETUDIANT', 'RESPONSABLE_MAINTENANCE', 'ADMIN', 'TECHNICIEN')")
    public ResponseEntity<Ticket> voirParId(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.getTicketById(id));
    }

    @PutMapping("/{id}/affecter/{idTechnicien}")
    @PreAuthorize("hasAnyRole('RESPONSABLE_MAINTENANCE', 'ADMIN')")
    public ResponseEntity<Ticket> affecter(@PathVariable Long id, @PathVariable Long idTechnicien) {
        return ResponseEntity.ok(ticketService.affecterTechnicien(id, idTechnicien));
    }

    @PostMapping("/{id}/commentaires")
    @PreAuthorize("hasAnyRole('ETUDIANT', 'RESPONSABLE_MAINTENANCE', 'ADMIN', 'TECHNICIEN')")
    public ResponseEntity<TicketCommentaire> ajouterCommentaire(@PathVariable Long id, @RequestBody TicketCommentaire commentaire) {
        return ResponseEntity.ok(ticketService.ajouterCommentaire(id, commentaire));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESPONSABLE_MAINTENANCE', 'ADMIN')")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        ticketService.supprimerTicket(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/valider")
    @PreAuthorize("hasAnyRole('RESPONSABLE_MAINTENANCE', 'ADMIN')")
    public ResponseEntity<Ticket> valider(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.validerTicket(id));
    }
}
