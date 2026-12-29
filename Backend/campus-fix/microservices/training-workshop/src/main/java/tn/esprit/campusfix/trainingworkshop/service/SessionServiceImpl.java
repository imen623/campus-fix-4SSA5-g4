package tn.esprit.campusfix.trainingworkshop.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.trainingworkshop.client.ExternalUserDto;
import tn.esprit.campusfix.trainingworkshop.client.IntegrationService;
import tn.esprit.campusfix.trainingworkshop.dto.SessionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.SessionResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatsResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatutRequest;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.repository.FormationRepository;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.PresenceRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionServiceImpl implements ISessionService {

    private final SessionRepository sessionRepository;
    private final FormationRepository formationRepository;
    private final InscriptionRepository inscriptionRepository;
    private final PresenceRepository presenceRepository;
    private final IntegrationService integrationService;

    @Override
    @Transactional
    public SessionResponse createSession(SessionRequest request) {
        log.debug("Creation d'une session pour la formation id={}", request.getFormationId());
        Formation formation = findFormationOrThrow(request.getFormationId());
        validateSessionDatesAndCapacity(request);

        Session session = new Session();
        session.setNbInscrits(0);
        applyRequest(request, formation, session, StatutSession.PLANIFIEE);
        return SessionResponse.fromEntity(sessionRepository.save(session));
    }

    @Override
    public List<SessionResponse> getAllSessions() {
        return sessionRepository.findAll()
                .stream()
                .map(SessionResponse::fromEntity)
                .toList();
    }

    @Override
    public SessionResponse getSessionById(Long id) {
        return SessionResponse.fromEntity(findSessionOrThrow(id));
    }

    @Override
    @Transactional
    public SessionResponse updateSession(Long id, SessionRequest request) {
        log.debug("Modification de la session id={}", id);
        Session session = findSessionOrThrow(id);
        Formation formation = findFormationOrThrow(request.getFormationId());
        validateSessionDatesAndCapacity(request);
        if (request.getCapaciteMax() < session.getNbInscrits()) {
            throw new BusinessValidationException(
                    "La capacite maximale (" + request.getCapaciteMax()
                            + ") ne peut pas etre inferieure au nombre d'inscrits confirmes ("
                            + session.getNbInscrits() + ")");
        }

        applyRequest(request, formation, session, session.getStatut());
        return SessionResponse.fromEntity(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public void deleteSession(Long id) {
        log.debug("Suppression de la session id={}", id);
        Session session = findSessionOrThrow(id);
        sessionRepository.delete(session);
    }

    @Override
    public List<SessionResponse> getSessionsByFormation(Long formationId) {
        if (!formationRepository.existsById(formationId)) {
            throw new ResourceNotFoundException("Formation introuvable avec l'identifiant " + formationId);
        }
        return sessionRepository.findByFormationIdOrderByDateDebutAscHeureDebutAsc(formationId)
                .stream()
                .map(SessionResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public SessionResponse updateStatut(Long id, SessionStatutRequest request) {
        log.debug("Mise a jour du statut de la session id={} -> {}", id, request.getStatut());
        Session session = findSessionOrThrow(id);
        session.setStatut(request.getStatut());
        return SessionResponse.fromEntity(sessionRepository.save(session));
    }

    @Override
    public SessionStatsResponse getSessionStats(Long id) {
        Session session = findSessionOrThrow(id);
        long nbListeAttente = inscriptionRepository.countBySessionIdAndStatut(
                id, StatutInscription.LISTE_ATTENTE);
        int capaciteMax = session.getCapaciteMax();
        int nbInscrits = session.getNbInscrits();
        double tauxRemplissage = capaciteMax > 0
                ? Math.round((nbInscrits * 10000.0 / capaciteMax)) / 100.0
                : 0.0;

        List<Presence> presences = presenceRepository.findByInscriptionSessionIdOrderByDateSeanceAscIdAsc(id);
        long nbPresents = presences.stream().filter(p -> p.getStatut() == StatutPresence.PRESENT).count();
        long nbRetards = presences.stream().filter(p -> p.getStatut() == StatutPresence.RETARD).count();
        long nbAbsents = presences.stream().filter(p -> p.getStatut() == StatutPresence.ABSENT).count();
        long nbExcuses = presences.stream().filter(p -> p.getStatut() == StatutPresence.EXCUSE).count();
        long totalPresences = presences.size();
        double tauxPresence = totalPresences > 0
                ? Math.round(((nbPresents + nbRetards) * 10000.0 / totalPresences)) / 100.0
                : 0.0;

        return new SessionStatsResponse(
                session.getId(),
                capaciteMax,
                nbInscrits,
                nbListeAttente,
                tauxRemplissage,
                totalPresences,
                nbPresents,
                nbRetards,
                nbAbsents,
                nbExcuses,
                tauxPresence
        );
    }

    private Formation findFormationOrThrow(Long formationId) {
        return formationRepository.findById(formationId)
                .orElseThrow(() -> new ResourceNotFoundException("Formation introuvable avec l'identifiant " + formationId));
    }

    private Session findSessionOrThrow(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable avec l'identifiant " + id));
    }

    private void validateSessionDatesAndCapacity(SessionRequest request) {
        if (request.getDateFin().isBefore(request.getDateDebut())) {
            throw new BusinessValidationException(
                    "La date de fin doit etre superieure ou egale a la date de debut");
        }
        if (request.getDateDebut().equals(request.getDateFin())
                && !request.getHeureFin().isAfter(request.getHeureDebut())) {
            throw new BusinessValidationException(
                    "L'heure de fin doit etre strictement superieure a l'heure de debut pour une session sur une meme journee");
        }
        if (request.getCapaciteMax() == null || request.getCapaciteMax() <= 0) {
            throw new BusinessValidationException("La capacite maximale doit etre strictement positive");
        }
    }

    private void applyRequest(
            SessionRequest request,
            Formation formation,
            Session session,
            StatutSession defaultStatut) {
        ExternalUserDto formateur = integrationService.getUser(request.getFormateurId());
        integrationService.getRoom(request.getSalleId());
        if (request.getEventId() != null) {
            integrationService.getEvent(request.getEventId());
        }

        String resolvedFormateurNom = request.getFormateurNom();
        if (resolvedFormateurNom == null || resolvedFormateurNom.isBlank()) {
            resolvedFormateurNom = formateur != null
                    ? (formateur.getPrenom() + " " + formateur.getNom()).trim()
                    : "Formateur #" + request.getFormateurId();
        } else {
            resolvedFormateurNom = resolvedFormateurNom.trim();
        }

        session.setFormation(formation);
        session.setDateDebut(request.getDateDebut());
        session.setDateFin(request.getDateFin());
        session.setHeureDebut(request.getHeureDebut());
        session.setHeureFin(request.getHeureFin());
        session.setFormateurId(request.getFormateurId());
        session.setFormateurNom(resolvedFormateurNom);
        session.setSalleId(request.getSalleId());
        session.setEventId(request.getEventId());
        session.setMode(request.getMode());
        session.setCapaciteMax(request.getCapaciteMax());
        session.setStatut(request.getStatut() != null ? request.getStatut() : defaultStatut);
    }
}
