package tn.esprit.campusfix.trainingworkshop.service;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceRequest;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceResponse;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceUpdateRequest;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.PresenceRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PresenceServiceImpl implements IPresenceService {

    private final PresenceRepository presenceRepository;
    private final InscriptionRepository inscriptionRepository;
    private final SessionRepository sessionRepository;

    @Override
    @Transactional
    public PresenceResponse createPresence(PresenceRequest request) {
        log.debug("Enregistrement de presence pour inscriptionId={} date={}",
                request.getInscriptionId(), request.getDateSeance());
        Inscription inscription = inscriptionRepository.findById(request.getInscriptionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inscription introuvable avec l'identifiant " + request.getInscriptionId()));

        validateInscriptionAndDate(inscription, request.getDateSeance());

        if (presenceRepository.existsByInscriptionIdAndDateSeance(
                inscription.getId(), request.getDateSeance())) {
            throw new ConflictException(
                    "Une presence existe deja pour l'inscription " + inscription.getId()
                            + " a la date " + request.getDateSeance());
        }

        Presence presence = new Presence();
        presence.setInscription(inscription);
        presence.setDateSeance(request.getDateSeance());
        presence.setStatut(request.getStatut());
        presence.setRemarque(trimToNull(request.getRemarque()));

        return PresenceResponse.fromEntity(presenceRepository.save(presence));
    }

    @Override
    public PresenceResponse getPresenceById(Long id) {
        return PresenceResponse.fromEntity(findPresenceOrThrow(id));
    }

    @Override
    @Transactional
    public PresenceResponse updatePresence(Long id, PresenceUpdateRequest request) {
        log.debug("Modification de la presence id={}", id);
        Presence presence = findPresenceOrThrow(id);

        Inscription inscription = presence.getInscription();
        LocalDate targetDate = request.getDateSeance() != null ? request.getDateSeance() : presence.getDateSeance();
        validateInscriptionAndDate(inscription, targetDate);

        if (!targetDate.equals(presence.getDateSeance())
                && presenceRepository.existsByInscriptionIdAndDateSeance(inscription.getId(), targetDate)) {
            throw new ConflictException(
                    "Une presence existe deja pour l'inscription " + inscription.getId()
                            + " a la date " + targetDate);
        }

        presence.setDateSeance(targetDate);
        presence.setStatut(request.getStatut());
        presence.setRemarque(trimToNull(request.getRemarque()));
        return PresenceResponse.fromEntity(presenceRepository.save(presence));
    }

    @Override
    @Transactional
    public void deletePresence(Long id) {
        log.debug("Suppression de la presence id={}", id);
        Presence presence = findPresenceOrThrow(id);
        presenceRepository.delete(presence);
    }

    @Override
    public List<PresenceResponse> getPresencesBySession(Long sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Session introuvable avec l'identifiant " + sessionId);
        }
        return presenceRepository.findByInscriptionSessionIdOrderByDateSeanceAscIdAsc(sessionId)
                .stream()
                .map(PresenceResponse::fromEntity)
                .toList();
    }

    @Override
    public List<PresenceResponse> getPresencesByInscription(Long inscriptionId) {
        if (!inscriptionRepository.existsById(inscriptionId)) {
            throw new ResourceNotFoundException("Inscription introuvable avec l'identifiant " + inscriptionId);
        }
        return presenceRepository.findByInscriptionIdOrderByDateSeanceAsc(inscriptionId)
                .stream()
                .map(PresenceResponse::fromEntity)
                .toList();
    }

    private Presence findPresenceOrThrow(Long id) {
        return presenceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presence introuvable avec l'identifiant " + id));
    }

    private void validateInscriptionAndDate(Inscription inscription, LocalDate dateSeance) {
        if (inscription.getStatut() != StatutInscription.CONFIRMEE) {
            throw new BusinessValidationException(
                    "La presence ne peut etre saisie que pour une inscription CONFIRMEE (statut actuel: "
                            + inscription.getStatut() + ")");
        }
        Session session = inscription.getSession();
        if (dateSeance.isBefore(session.getDateDebut()) || dateSeance.isAfter(session.getDateFin())) {
            throw new BusinessValidationException(
                    "La date de seance (" + dateSeance + ") doit etre comprise entre "
                            + session.getDateDebut() + " et " + session.getDateFin());
        }
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
