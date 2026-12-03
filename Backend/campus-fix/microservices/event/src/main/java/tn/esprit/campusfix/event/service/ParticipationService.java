package tn.esprit.campusfix.event.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.event.dto.ParticipationRequest;
import tn.esprit.campusfix.event.dto.ParticipationResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.Participation;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.entity.StatutParticipation;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ResourceNotFoundException;
import tn.esprit.campusfix.event.mapper.ParticipationMapper;
import tn.esprit.campusfix.event.messaging.EventMessageProducer;
import tn.esprit.campusfix.event.messaging.EventRegistrationCreatedEvent;
import tn.esprit.campusfix.event.repository.EvenementRepository;
import tn.esprit.campusfix.event.repository.ParticipationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service métier gérant les inscriptions et participations aux événements.
 */
@Service
@Transactional
public class ParticipationService {

    private static final Logger log = LoggerFactory.getLogger(ParticipationService.class);

    private final ParticipationRepository participationRepository;
    private final EvenementRepository evenementRepository;
    private final ParticipationMapper participationMapper;
    private final EventMessageProducer eventMessageProducer;

    public ParticipationService(ParticipationRepository participationRepository,
                                EvenementRepository evenementRepository,
                                ParticipationMapper participationMapper,
                                EventMessageProducer eventMessageProducer) {
        this.participationRepository = participationRepository;
        this.evenementRepository = evenementRepository;
        this.participationMapper = participationMapper;
        this.eventMessageProducer = eventMessageProducer;
    }

    /**
     * Inscrit un utilisateur à un événement selon les règles métier.
     *
     * @param evenementId Identifiant de l'événement
     * @param request Données de la demande d'inscription
     * @return Participation créée ou réactivée
     */
    public ParticipationResponse inscrire(Long evenementId, ParticipationRequest request) {
        log.info("Inscription de l'utilisateur {} à l'événement {}", request.getUtilisateurId(), evenementId);

        Evenement evenement = evenementRepository.findById(evenementId)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable avec l'identifiant " + evenementId));

        // Règle 1 : On ne peut s'inscrire qu'à un événement au statut PUBLIE
        if (evenement.getStatut() != StatutEvenement.PUBLIE) {
            throw new ConflictException("Impossible de s'inscrire : l'événement n'est pas au statut PUBLIE (statut actuel : " + evenement.getStatut() + ")");
        }

        // Vérification de la participation existante pour ce couple (evenementId, utilisateurId)
        Optional<Participation> participationExistanteOpt = participationRepository.findByEvenementIdAndUtilisateurId(
                evenementId,
                request.getUtilisateurId()
        );

        // Règle 3 : Refuser la double inscription du même utilisateur (409)
        if (participationExistanteOpt.isPresent()) {
            Participation existante = participationExistanteOpt.get();
            if (existante.getStatut() == StatutParticipation.INSCRIT) {
                throw new ConflictException("L'utilisateur " + request.getUtilisateurId() + " est déjà inscrit à cet événement.");
            }
        }

        // Règle 2 : Refuser l'inscription si la capacité maximale est atteinte (compter les participations INSCRIT)
        long nombreInscrits = participationRepository.countByEvenementIdAndStatut(evenementId, StatutParticipation.INSCRIT);
        if (nombreInscrits >= evenement.getCapaciteMax()) {
            throw new ConflictException("La capacité maximale de l'événement (" + evenement.getCapaciteMax() + " places) est atteinte.");
        }

        Participation saved;
        if (participationExistanteOpt.isPresent()) {
            // Réactivation d'une inscription préalablement annulée
            Participation existante = participationExistanteOpt.get();
            existante.setStatut(StatutParticipation.INSCRIT);
            existante.setDateParticipation(LocalDateTime.now());
            saved = participationRepository.save(existante);
        } else {
            // Nouvelle inscription
            Participation participation = participationMapper.toEntity(request, evenementId);
            saved = participationRepository.save(participation);
        }

        // Communication asynchrone : publication RabbitMQ
        EventRegistrationCreatedEvent event = new EventRegistrationCreatedEvent(
                evenement.getId(),
                saved.getUtilisateurId(),
                saved.getDateParticipation(),
                evenement.getTitre()
        );
        eventMessageProducer.envoyerEventRegistrationCreated(event);

        return participationMapper.toResponse(saved);
    }

    /**
     * Annule l'inscription d'un utilisateur à un événement.
     *
     * @param evenementId Identifiant de l'événement
     * @param utilisateurId Identifiant de l'utilisateur
     */
    public void annulerInscription(Long evenementId, Long utilisateurId) {
        log.info("Annulation de l'inscription de l'utilisateur {} à l'événement {}", utilisateurId, evenementId);

        // Vérification de l'existence de l'événement
        if (!evenementRepository.existsById(evenementId)) {
            throw new ResourceNotFoundException("Événement introuvable avec l'identifiant " + evenementId);
        }

        Participation participation = participationRepository.findByEvenementIdAndUtilisateurId(evenementId, utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune participation trouvée pour l'utilisateur "
                        + utilisateurId + " à l'événement " + evenementId));

        participation.setStatut(StatutParticipation.ANNULE);
        participationRepository.save(participation);
    }

    /**
     * Liste les participants à un événement donné.
     *
     * @param evenementId Identifiant de l'événement
     * @return Liste des participations
     */
    @Transactional(readOnly = true)
    public List<ParticipationResponse> listerParticipantsEvenement(Long evenementId) {
        if (!evenementRepository.existsById(evenementId)) {
            throw new ResourceNotFoundException("Événement introuvable avec l'identifiant " + evenementId);
        }
        return participationRepository.findByEvenementId(evenementId).stream()
                .map(participationMapper::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Liste les participations d'un utilisateur donné.
     *
     * @param utilisateurId Identifiant de l'utilisateur
     * @return Liste des participations
     */
    @Transactional(readOnly = true)
    public List<ParticipationResponse> listerParticipationsUtilisateur(Long utilisateurId) {
        return participationRepository.findByUtilisateurId(utilisateurId).stream()
                .map(participationMapper::toResponse)
                .collect(Collectors.toList());
    }
}
