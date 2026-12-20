package tn.esprit.campusfix.intervention.repository;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {
    List<Intervention> findByTechnicienAffecteId(Long technicienId);
    List<Intervention> findBySignalementId(Long signalementId);
    List<Intervention> findByTechnicienAffecteIdAndStatutAndDatePlanifieeBeforeOrderByDatePlanifieeAsc(
            Long technicienId, StatutIntervention statut, LocalDateTime limite);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select intervention from Intervention intervention where intervention.id = :id")
    Optional<Intervention> findByIdForUpdate(@Param("id") Long id);
}
