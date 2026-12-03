package tn.esprit.campusfix.trainingworkshop.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    Optional<Inscription> findBySessionIdAndUserId(Long sessionId, Long userId);

    Optional<Inscription> findFirstBySessionIdAndStatutOrderByDateInscriptionAscIdAsc(
            Long sessionId, StatutInscription statut);

    List<Inscription> findBySessionIdOrderByDateInscriptionAsc(Long sessionId);

    List<Inscription> findByUserIdOrderByDateInscriptionDesc(Long userId);

    long countBySessionIdAndStatut(Long sessionId, StatutInscription statut);
}
