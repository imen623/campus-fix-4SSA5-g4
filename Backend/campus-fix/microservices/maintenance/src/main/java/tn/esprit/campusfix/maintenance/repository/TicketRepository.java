package tn.esprit.campusfix.maintenance.repository;

import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.enums.StatutTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    // Requêtes générées automatiquement par Spring Data JPA
    List<Ticket> findByStatut(StatutTicket statut);
    List<Ticket> findByIdUserCreateur(Long idUserCreateur);
    List<Ticket> findByIdTechnicienAssigne(Long idTechnicien);
}