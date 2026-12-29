package tn.esprit.campusfix.trainingworkshop.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.trainingworkshop.client.IntegrationService;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionResponse;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.messaging.TrainingEventProducer;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InscriptionServiceImpl implements IInscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final SessionRepository sessionRepository;
    private final IntegrationService integrationService;
    private final TrainingEventProducer trainingEventProducer;

    @Override
    @Transactional
    public InscriptionResponse createInscription(InscriptionRequest request) {
        log.debug("Inscription userId={} a la sessionId={}", request.getUserId(), request.getSessionId());
        Session session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Session introuvable avec l'identifiant " + request.getSessionId()));

        if (session.getStatut() == StatutSession.ANNULEE || session.getStatut() == StatutSession.TERMINEE) {
            throw new BusinessValidationException(
                    "Impossible de s'inscrire a une session ayant le statut " + session.getStatut());
        }

        Optional<Inscription> existingOpt = inscriptionRepository.findBySessionIdAndUserId(
                session.getId(), request.getUserId());
        if (existingOpt.isPresent() && existingOpt.get().getStatut() != StatutInscription.ANNULEE) {
            throw new ConflictException(
                    "L'utilisateur " + request.getUserId() + " est deja inscrit a la session " + session.getId());
        }

        // Verification non bloquante de l'utilisateur (mock ou Feign avec fallback)
        integrationService.getUser(request.getUserId());

        Inscription inscription = existingOpt.orElseGet(Inscription::new);
        inscription.setSession(session);
        inscription.setUserId(request.getUserId());
        inscription.setDateInscription(LocalDateTime.now());

        if (session.getNbInscrits() >= session.getCapaciteMax()
                || session.getStatut() == StatutSession.COMPLETE) {
            inscription.setStatut(StatutInscription.LISTE_ATTENTE);
            session.setStatut(StatutSession.COMPLETE);
        } else {
            inscription.setStatut(StatutInscription.CONFIRMEE);
            session.setNbInscrits(session.getNbInscrits() + 1);
            if (session.getNbInscrits() >= session.getCapaciteMax()) {
                session.setStatut(StatutSession.COMPLETE);
            }
        }

        sessionRepository.save(session);
        Inscription saved = inscriptionRepository.save(inscription);
        if (trainingEventProducer != null) {
            trainingEventProducer.publishInscriptionCreated(saved);
        }
        return InscriptionResponse.fromEntity(saved);
    }

    @Override
    public InscriptionResponse getInscriptionById(Long id) {
        return InscriptionResponse.fromEntity(findInscriptionOrThrow(id));
    }

    @Override
    @Transactional
    public void cancelInscription(Long id) {
        log.debug("Annulation de l'inscription id={}", id);
        Inscription inscription = findInscriptionOrThrow(id);
        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new BusinessValidationException("Cette inscription est deja annulee");
        }

        boolean wasConfirmed = inscription.getStatut() == StatutInscription.CONFIRMEE;
        inscription.setStatut(StatutInscription.ANNULEE);
        inscriptionRepository.save(inscription);
        if (trainingEventProducer != null) {
            trainingEventProducer.publishInscriptionCancelled(inscription);
        }

        if (wasConfirmed) {
            Session session = inscription.getSession();
            Optional<Inscription> oldestWaiting = inscriptionRepository
                    .findFirstBySessionIdAndStatutOrderByDateInscriptionAscIdAsc(
                            session.getId(), StatutInscription.LISTE_ATTENTE);

            if (oldestWaiting.isPresent()) {
                Inscription promoted = oldestWaiting.get();
                promoted.setStatut(StatutInscription.CONFIRMEE);
                inscriptionRepository.save(promoted);
                if (trainingEventProducer != null) {
                    trainingEventProducer.publishInscriptionPromoted(promoted);
                }
                log.info("Inscription id={} promue depuis la liste d'attente vers CONFIRMEE", promoted.getId());
            } else {
                session.setNbInscrits(Math.max(0, session.getNbInscrits() - 1));
                if (session.getStatut() == StatutSession.COMPLETE) {
                    session.setStatut(StatutSession.OUVERTE);
                }
                sessionRepository.save(session);
            }
        }
    }

    @Override
    public List<InscriptionResponse> getInscriptionsBySession(Long sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Session introuvable avec l'identifiant " + sessionId);
        }
        return inscriptionRepository.findBySessionIdOrderByDateInscriptionAsc(sessionId)
                .stream()
                .map(InscriptionResponse::fromEntity)
                .toList();
    }

    @Override
    public List<InscriptionResponse> getInscriptionsByUser(Long userId) {
        return inscriptionRepository.findByUserIdOrderByDateInscriptionDesc(userId)
                .stream()
                .map(InscriptionResponse::fromEntity)
                .toList();
    }

    private Inscription findInscriptionOrThrow(Long id) {
        return inscriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inscription introuvable avec l'identifiant " + id));
    }
}
