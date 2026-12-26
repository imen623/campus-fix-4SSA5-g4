package tn.esprit.campusfix.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;

import java.util.List;

/**
 * Répertoire d'accès aux données pour l'entité Evenement.
 */
@Repository
public interface EvenementRepository extends JpaRepository<Evenement, Long> {

    boolean existsByClubId(Long clubId);

    /**
     * Recherche des événements avec des filtres optionnels par clubId et par statut.
     *
     * @param clubId Identifiant optionnel du club
     * @param statut Statut optionnel de l'événement
     * @return Liste des événements correspondants
     */
    @Query("SELECT e FROM Evenement e WHERE (:clubId IS NULL OR e.clubId = :clubId) AND (:statut IS NULL OR e.statut = :statut)")
    List<Evenement> findWithFilters(@Param("clubId") Long clubId, @Param("statut") StatutEvenement statut);
}
