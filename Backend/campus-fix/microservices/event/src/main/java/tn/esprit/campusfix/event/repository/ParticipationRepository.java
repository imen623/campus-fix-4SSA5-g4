package tn.esprit.campusfix.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.campusfix.event.entity.Participation;
import tn.esprit.campusfix.event.entity.StatutParticipation;

import java.util.List;
import java.util.Optional;

/**
 * Répertoire d'accès aux données pour l'entité Participation.
 */
@Repository
public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    /**
     * Compte le nombre de participations pour un événement ayant un statut donné.
     *
     * @param evenementId Identifiant de l'événement
     * @param statut Statut de la participation (ex: INSCRIT)
     * @return Nombre de participations correspondantes
     */
    long countByEvenementIdAndStatut(Long evenementId, StatutParticipation statut);

    /**
     * Recherche une participation par événement et utilisateur.
     *
     * @param evenementId Identifiant de l'événement
     * @param utilisateurId Identifiant de l'utilisateur
     * @return Participation optionnelle trouvée
     */
    Optional<Participation> findByEvenementIdAndUtilisateurId(Long evenementId, Long utilisateurId);

    /**
     * Vérifie s'il existe une participation avec ce statut pour un utilisateur sur un événement.
     *
     * @param evenementId Identifiant de l'événement
     * @param utilisateurId Identifiant de l'utilisateur
     * @param statut Statut de la participation
     * @return vrai si elle existe, faux sinon
     */
    boolean existsByEvenementIdAndUtilisateurIdAndStatut(Long evenementId, Long utilisateurId, StatutParticipation statut);

    /**
     * Liste toutes les participations associées à un événement.
     *
     * @param evenementId Identifiant de l'événement
     * @return Liste des participations
     */
    List<Participation> findByEvenementId(Long evenementId);

    /**
     * Liste toutes les participations associées à un utilisateur.
     *
     * @param utilisateurId Identifiant de l'utilisateur
     * @return Liste des participations
     */
    List<Participation> findByUtilisateurId(Long utilisateurId);
}
