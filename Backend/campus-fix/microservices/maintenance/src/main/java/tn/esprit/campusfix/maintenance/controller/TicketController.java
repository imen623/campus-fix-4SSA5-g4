package tn.esprit.campusfix.maintenance.controller;

import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.entity.TicketCommentaire;
import tn.esprit.campusfix.maintenance.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    public ResponseEntity<Ticket> creer(@RequestBody Ticket ticket) {
        return ResponseEntity.ok(ticketService.creerTicket(ticket));
    }

    @GetMapping
    public ResponseEntity<List<Ticket>> listerTous() {
        return ResponseEntity.ok(ticketService.getAllTickets());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Ticket> voirParId(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.getTicketById(id));
    }

    @PutMapping("/{id}/affecter/{idTechnicien}")
    public ResponseEntity<Ticket> affecter(@PathVariable Long id, @PathVariable Long idTechnicien) {
        return ResponseEntity.ok(ticketService.affecterTechnicien(id, idTechnicien));
    }

    @PostMapping("/{id}/commentaires")
    public ResponseEntity<TicketCommentaire> ajouterCommentaire(@PathVariable Long id, @RequestBody TicketCommentaire commentaire) {
        return ResponseEntity.ok(ticketService.ajouterCommentaire(id, commentaire));
    }
}