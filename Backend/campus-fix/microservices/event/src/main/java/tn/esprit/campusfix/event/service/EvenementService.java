package tn.esprit.campusfix.event.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.event.client.RoomResourceServiceValidator;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ResourceNotFoundException;
import tn.esprit.campusfix.event.mapper.EvenementMapper;
import tn.esprit.campusfix.event.repository.EvenementRepository;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service métier gérant le cycle de vie et les opérations sur les événements.
 */
@Service
@Transactional
public class EvenementService {

    private static final Logger log = LoggerFactory.getLogger(EvenementService.class);

    private final EvenementRepository evenementRepository;
    private final EvenementMapper evenementMapper;
    private final RoomResourceServiceValidator roomResourceServiceValidator;

    public EvenementService(EvenementRepository evenementRepository,
                            EvenementMapper evenementMapper,
                            RoomResourceServiceValidator roomResourceServiceValidator) {
        this.evenementRepository = evenementRepository;
        this.evenementMapper = evenementMapper;
        this.roomResourceServiceValidator = roomResourceServiceValidator;
    }

    /**
     * Crée un nouvel événement avec un statut initial BROUILLON et réserve la salle associée si précisée.
     *
     * @param request Données de création de l'événement
     * @return Événement créé
     */
    public EvenementResponse creerEvenement(EvenementRequest request) {
        log.info("Création d'un événement : {}", request.getTitre());

        Evenement evenement = evenementMapper.toEntity(request);
        Evenement saved = evenementRepository.save(evenement);

        // Règle métier : réserver la salle via le Room & Resource Service (Feign).
        // En cas de refus (409, 400) ou d'indisponibilité (503), l'exception annule la transaction.
        roomResourceServiceValidator.reserverSalle(saved);

        log.info("Événement créé avec succès avec l'ID {}", saved.getId());
        return evenementMapper.toResponse(saved);
    }

    /**
     * Modifie un événement existant.
     * Règles métier : impossible de modifier un événement TERMINE ou ANNULE ;
     * si la salle ou les dates changent, la réservation de salle est remplacée.
     *
     * @param id Identifiant de l'événement à modifier
     * @param request Nouvelles données de l'événement
     * @return Événement modifié
     */
    public EvenementResponse modifierEvenement(Long id, EvenementRequest request) {
        log.info("Modification de l'événement ID {}", id);
        Evenement evenement = evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + id));

        // Règle métier : on ne peut pas modifier un événement TERMINE ou ANNULE
        if (evenement.getStatut() == StatutEvenement.TERMINE || evenement.getStatut() == StatutEvenement.ANNULE) {
            throw new ConflictException("Impossible de modifier un événement avec le statut " + evenement.getStatut());
        }

        // Copie de l'état actuel, car le mapper modifie directement l'entité
        Evenement ancien = new Evenement(evenement.getId(), evenement.getTitre(), evenement.getDescription(),
                evenement.getDateDebut(), evenement.getDateFin(), evenement.getSalleId(),
                evenement.getOrganisateurId(), evenement.getCapaciteMax(), evenement.getStatut());

        evenementMapper.updateEntityFromRequest(evenement, request);
        Evenement updated = evenementRepository.save(evenement);

        // En cas de refus (409, 400) ou d'indisponibilité (503), l'exception annule la modification.
        if (reservationAChanger(ancien, updated)) {
            roomResourceServiceValidator.remplacerReservation(ancien, updated);
        }
        return evenementMapper.toResponse(updated);
    }

    private static boolean reservationAChanger(Evenement ancien, Evenement nouveau) {
        if (ancien.getSalleId() == null && nouveau.getSalleId() == null) {
            return false;
        }
        return !Objects.equals(ancien.getSalleId(), nouveau.getSalleId())
                || !Objects.equals(ancien.getDateDebut(), nouveau.getDateDebut())
                || !Objects.equals(ancien.getDateFin(), nouveau.getDateFin());
    }

    /**
     * Supprime un événement par son identifiant et libère sa salle.
     *
     * @param id Identifiant de l'événement à supprimer
     */
    public void supprimerEvenement(Long id) {
        log.info("Suppression de l'événement ID {}", id);
        Evenement evenement = evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + id));
        evenementRepository.delete(evenement);

        // Libérer la salle : si Room & Resource est indisponible (503), la suppression est annulée.
        if (evenement.getSalleId() != null) {
            roomResourceServiceValidator.annulerReservations(id);
        }
    }

    /**
     * Liste les événements avec un filtre optionnel par statut.
     *
     * @param statut Filtre optionnel sur le statut
     * @return Liste des événements correspondants
     */
    @Transactional(readOnly = true)
    public List<EvenementResponse> listerEvenements(StatutEvenement statut) {
        return evenementRepository.findWithFilters(statut).stream()
                .map(evenementMapper::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Recherche un événement par son identifiant.
     *
     * @param id Identifiant de l'événement
     * @return Événement trouvé
     */
    @Transactional(readOnly = true)
    public EvenementResponse trouverParId(Long id) {
        Evenement evenement = evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + id));
        return evenementMapper.toResponse(evenement);
    }

    /**
     * Publie un événement (passage au statut PUBLIE).
     *
     * @param id Identifiant de l'événement
     * @return Événement mis à jour
     */
    public EvenementResponse publierEvenement(Long id) {
        log.info("Publication de l'événement ID {}", id);
        Evenement evenement = evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + id));

        if (evenement.getStatut() == StatutEvenement.ANNULE || evenement.getStatut() == StatutEvenement.TERMINE) {
            throw new ConflictException("Impossible de publier un événement ayant le statut " + evenement.getStatut());
        }

        evenement.setStatut(StatutEvenement.PUBLIE);
        Evenement saved = evenementRepository.save(evenement);
        return evenementMapper.toResponse(saved);
    }

    /**
     * Annule un événement (passage au statut ANNULE).
     *
     * @param id Identifiant de l'événement
     * @return Événement mis à jour
     */
    public EvenementResponse annulerEvenement(Long id) {
        log.info("Annulation de l'événement ID {}", id);
        Evenement evenement = evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + id));

        if (evenement.getStatut() == StatutEvenement.TERMINE) {
            throw new ConflictException("Impossible d'annuler un événement déjà terminé.");
        }

        evenement.setStatut(StatutEvenement.ANNULE);
        Evenement saved = evenementRepository.save(evenement);

        // Libérer la salle : si Room & Resource est indisponible (503), l'annulation est refusée.
        if (evenement.getSalleId() != null) {
            roomResourceServiceValidator.annulerReservations(id);
        }
        return evenementMapper.toResponse(saved);
    }
}
