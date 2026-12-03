package tn.esprit.campusfix.maintenance.repository;

import tn.esprit.campusfix.maintenance.entity.TicketCommentaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TicketCommentaireRepository extends JpaRepository<TicketCommentaire, Long> {
}