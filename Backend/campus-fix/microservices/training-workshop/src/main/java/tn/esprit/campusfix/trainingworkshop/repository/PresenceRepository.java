package tn.esprit.campusfix.trainingworkshop.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;

public interface PresenceRepository extends JpaRepository<Presence, Long> {

    boolean existsByInscriptionIdAndDateSeance(Long inscriptionId, LocalDate dateSeance);

    List<Presence> findByInscriptionSessionIdOrderByDateSeanceAscIdAsc(Long sessionId);

    List<Presence> findByInscriptionIdOrderByDateSeanceAsc(Long inscriptionId);
}
