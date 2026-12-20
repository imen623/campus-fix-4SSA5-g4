package tn.esprit.campusfix.intervention.service;

import tn.esprit.campusfix.intervention.domain.*;
import tn.esprit.campusfix.intervention.repository.*;
import tn.esprit.campusfix.intervention.client.UserClient;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;
import tn.esprit.campusfix.intervention.event.InterventionStatutEvent;
import feign.FeignException;
import feign.RetryableException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Instant;
import java.util.UUID;
import java.util.Objects;

@Service
@AllArgsConstructor
@Slf4j
public class InterventionServiceImpl implements InterventionService {
    private static final ZoneId ZONE_TUNIS = ZoneId.of("Africa/Tunis");
    private final InterventionRepository interventionRepository;
    private final InspectionRepository inspectionRepository;
    private final RapportInterventionRepository rapportRepository;
    private final UserClient userClient;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public List<Intervention> retrieveAllInterventions() {
        return interventionRepository.findAll();
    }

    @Override
    public Intervention retrieveIntervention(Long id) {
        return interventionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intervention introuvable"));
    }

    @Override
    public TechnicienResponse retrieveTechnicien(Long interventionId) {
        Intervention intervention = retrieveIntervention(interventionId);
        Long technicienId = intervention.getTechnicienAffecteId();
        if (technicienId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun technicien affecte a cette intervention");
        }
        try {
            TechnicienResponse technicien = userClient.retrieveUser(technicienId);
            if (technicien == null || technicien.id() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reponse invalide du service User");
            }
            return technicien;
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Technicien introuvable dans le service User", exception);
        } catch (FeignException.ServiceUnavailable | RetryableException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service User est indisponible", exception);
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Erreur lors de la consultation du service User", exception);
        }
    }


    
    @Override
    @Scheduled(cron = "0 0 0 * * *", zone = "Africa/Tunis")
    // @Scheduled(fixedRate = 5000)
    public void afficherAlertesEtRappels() {
        LocalDateTime maintenant = LocalDateTime.now(ZONE_TUNIS);
        LocalDateTime finJournee = maintenant.toLocalDate().plusDays(1).atStartOfDay();
        List<Intervention> interventions = interventionRepository
                .findByStatutAndDatePlanifieeBeforeOrderByDatePlanifieeAsc(
                        StatutIntervention.PLANIFIEE, finJournee);

        if (interventions.isEmpty()) {
            log.info("[SCHEDULER] Aucune intervention en retard ou prevue aujourd'hui.");
            return;
        }

        for (Intervention intervention : interventions) {
            String contact = "id=" + intervention.getTechnicienAffecteId()
                    + " (coordonnees indisponibles)";
            try {
                TechnicienResponse technicien = retrieveTechnicien(intervention.getId());
                contact = technicien.prenom() + " " + technicien.nom() + " <" + technicien.email() + ">";
            } catch (ResponseStatusException exception) {
                log.warn("[SCHEDULER] Coordonnees du technicien {} indisponibles pour l'intervention {} : {}",
                        intervention.getTechnicienAffecteId(), intervention.getId(), exception.getReason());
            }

            if (intervention.getDatePlanifiee().isBefore(maintenant)) {
                log.warn("[ALERTE RETARD] Intervention {} | {} | Date planifiee : {} | Technicien : {}",
                        intervention.getId(), intervention.getDescription(), intervention.getDatePlanifiee(), contact);
            } else {
                log.info("[RAPPEL DU JOUR] Intervention {} | {} | Date planifiee : {} | Technicien : {}",
                        intervention.getId(), intervention.getDescription(), intervention.getDatePlanifiee(), contact);
            }
        }
    }

    @Override
    @Transactional
    public Intervention addIntervention(Intervention valeur) {
        valeur.setId(null);
        valeur.setDateCreation(LocalDateTime.now());
        valeur.setDateMiseAJour(LocalDateTime.now());

        if (valeur.getStatut() == null) valeur.setStatut(StatutIntervention.PLANIFIEE);
        verifierDates(valeur);

        Intervention intervention = interventionRepository.save(valeur);
        publierChangementStatut(null, intervention);
        return intervention;
    }

    @Override
    @Transactional
    public Intervention modifyIntervention(Long id, Intervention valeur) {
        Intervention existant = retrieveIntervention(id);
        StatutIntervention ancienStatut = existant.getStatut();
        existant.setDateMiseAJour(LocalDateTime.now());
        existant.setDatePlanifiee(valeur.getDatePlanifiee());
        existant.setDateDebut(valeur.getDateDebut());
        existant.setDateFin(valeur.getDateFin());
        existant.setStatut(valeur.getStatut() == null ? existant.getStatut() : valeur.getStatut());
        existant.setDescription(valeur.getDescription());
        existant.setSignalementId(valeur.getSignalementId());
        existant.setEquipementId(valeur.getEquipementId());
        existant.setDemandeurId(valeur.getDemandeurId());
        existant.setTechnicienAffecteId(valeur.getTechnicienAffecteId());
        verifierDates(existant);
        Intervention intervention = interventionRepository.save(existant);
        publierChangementStatut(ancienStatut, intervention);
        return intervention;
    }

    @Override
    @Transactional
    public void removeIntervention(Long id) {
        retrieveIntervention(id);

        if (inspectionRepository.existsByIntervention_Id(id) || rapportRepository.existsByIntervention_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Intervention liee a des inspections ou a un rapport");
        }

        interventionRepository.deleteById(id);
    }

    @Override
    public List<Intervention> retrieveByTechnicien(Long technicienId) {
        return interventionRepository.findByTechnicienAffecteId(technicienId);
    }

    @Override
    public List<Intervention> retrieveBySignalement(Long signalementId) {
        return interventionRepository.findBySignalementId(signalementId);
    }

    @Override
    @Transactional
    public Intervention changerStatut(Long id, StatutIntervention statut) {
        if (statut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut obligatoire");
        }
        Intervention existant = retrieveIntervention(id);
        StatutIntervention ancienStatut = existant.getStatut();
        existant.setDateMiseAJour(LocalDateTime.now());
        existant.setStatut(statut);
        verifierAffectation(existant);
        Intervention intervention = interventionRepository.save(existant);
        publierChangementStatut(ancienStatut, intervention);
        return intervention;
    }

    @Override
    @Transactional
    public Intervention prendreEnCharge(Long id, Long technicienId) {
        if (technicienId == null || technicienId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Technicien obligatoire et positif");
        }
        Intervention intervention = interventionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intervention introuvable"));
        if (intervention.getTechnicienAffecteId() != null
                && !Objects.equals(intervention.getTechnicienAffecteId(), technicienId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Intervention deja affectee a un autre technicien");
        }
        if (intervention.getStatut() == StatutIntervention.EN_COURS) {
            return intervention;
        }
        if (intervention.getStatut() != StatutIntervention.PLANIFIEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seule une intervention planifiee peut etre prise en charge");
        }
        StatutIntervention ancienStatut = intervention.getStatut();
        intervention.setTechnicienAffecteId(technicienId);
        intervention.setStatut(StatutIntervention.EN_COURS);
        if (intervention.getDateDebut() == null) {
            intervention.setDateDebut(LocalDateTime.now(ZONE_TUNIS));
        }
        intervention.setDateMiseAJour(LocalDateTime.now(ZONE_TUNIS));
        verifierDates(intervention);
        Intervention saved = interventionRepository.save(intervention);
        publierChangementStatut(ancienStatut, saved);
        return saved;
    }

    private void publierChangementStatut(StatutIntervention ancienStatut, Intervention intervention) {
        StatutIntervention nouveauStatut = intervention.getStatut();
        if (ancienStatut == nouveauStatut || nouveauStatut == StatutIntervention.PLANIFIEE) {
            return;
        }
        eventPublisher.publishEvent(new InterventionStatutEvent(
                UUID.randomUUID().toString(), intervention.getId(), intervention.getSignalementId(),
                ancienStatut, nouveauStatut, Instant.now()));
    }


    private void verifierDates(Intervention intervention) {
        verifierAffectation(intervention);
        if (intervention.getDateDebut() != null && intervention.getDateFin() != null
                && intervention.getDateFin().isBefore(intervention.getDateDebut())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date de fin doit etre apres la date de debut");
        }
    }

    private void verifierAffectation(Intervention intervention) {
        if ((intervention.getStatut() == StatutIntervention.EN_COURS
                || intervention.getStatut() == StatutIntervention.TERMINEE)
                && intervention.getTechnicienAffecteId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un technicien doit etre affecte avant de commencer ou terminer une intervention");
        }
    }

}
