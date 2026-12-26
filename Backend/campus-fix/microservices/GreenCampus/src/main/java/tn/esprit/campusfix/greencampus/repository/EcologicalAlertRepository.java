package tn.esprit.campusfix.greencampus.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;

public interface EcologicalAlertRepository extends MongoRepository<EcologicalAlert, String> {
    List<EcologicalAlert> findByBilanId(String bilanId);

    Page<EcologicalAlert> findByDate(LocalDate date, Pageable pageable);

    Page<EcologicalAlert> findByStatut(AlertStatus statut, Pageable pageable);

    Page<EcologicalAlert> findByDateAndStatut(LocalDate date, AlertStatus statut, Pageable pageable);

    @Query("{'_id': ?0, 'statut': 'OUVERTE'}")
    @Update("{'$set': {'statut': 'TRAITEE', 'commentaire': ?1, 'traiteeLe': ?2, 'traiteePar': ?3}}")
    long traiterSiOuverte(String id, String commentaire, Instant traiteeLe, String traiteePar);
}
