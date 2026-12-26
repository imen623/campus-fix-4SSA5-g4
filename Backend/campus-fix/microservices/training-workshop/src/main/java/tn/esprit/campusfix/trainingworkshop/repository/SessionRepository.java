package tn.esprit.campusfix.trainingworkshop.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusfix.trainingworkshop.entities.Session;

public interface SessionRepository extends JpaRepository<Session, Long> {

    boolean existsByFormationId(Long formationId);

    List<Session> findByFormationIdOrderByDateDebutAscHeureDebutAsc(Long formationId);
}
