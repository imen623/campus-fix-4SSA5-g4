package tn.esprit.campusfix.maintenance.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.maintenance.config.RabbitMQConfig;
import tn.esprit.campusfix.maintenance.dto.InterventionStatutEvent;
import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.enums.StatutTicket;
import tn.esprit.campusfix.maintenance.repository.TicketRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterventionConsumer {

    private static final Set<String> STATUTS_INTERVENTION = Set.of("EN_COURS", "TERMINEE", "ANNULEE");
    private static final Set<StatutTicket> STATUTS_PROTEGES =
            Set.of(StatutTicket.RESOLU, StatutTicket.CLOTURE, StatutTicket.ANNULE);

    private final TicketRepository ticketRepository;
    private final ObjectMapper objectMapper;

    @RabbitListener(id = "maintenanceInterventionConsumer", queues = RabbitMQConfig.INTERVENTION_QUEUE)
    @Transactional
    public void recevoirChangementStatut(String message) {
        InterventionStatutEvent evenement = lireEvenement(message);
        // Le contrat utilise signalementId pour identifier le ticket Maintenance.
        Ticket ticket = ticketRepository.findById(evenement.signalementId())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException(
                        "Ticket Maintenance introuvable : " + evenement.signalementId()
                                + " (eventId=" + evenement.eventId() + ")"));

        StatutTicket ancienStatut = ticket.getStatut();
        if (ancienStatut != null && STATUTS_PROTEGES.contains(ancienStatut)) {
            log.info("Evenement {} ignore : ticket {} deja {}",
                    evenement.eventId(), ticket.getIdTicket(), ancienStatut);
            return;
        }

        StatutTicket nouveauStatut = switch (evenement.nouveauStatut()) {
            case "EN_COURS" -> StatutTicket.EN_COURS;
            // Pour ce contrat, TERMINEE confirme la resolution par l'intervention.
            case "TERMINEE" -> StatutTicket.RESOLU;
            // L'annulation de l'intervention laisse le ticket a replanifier.
            case "ANNULEE" -> ticket.getIdTechnicienAssigne() == null ? StatutTicket.OUVERT : StatutTicket.AFFECTE;
            default -> throw new AmqpRejectAndDontRequeueException("Statut Intervention non pris en charge");
        };

        if (ancienStatut == nouveauStatut) {
            log.debug("Evenement {} sans changement : ticket {} deja {}",
                    evenement.eventId(), ticket.getIdTicket(), ancienStatut);
            return;
        }
        ticket.setStatut(nouveauStatut);
        ticketRepository.save(ticket);
        log.info("Evenement Intervention {} traite : ticket {} passe de {} a {} (intervention {})",
                evenement.eventId(), ticket.getIdTicket(), ancienStatut, nouveauStatut, evenement.interventionId());
    }

    private InterventionStatutEvent lireEvenement(String message) {
        if (message == null || message.isBlank()) {
            throw new AmqpRejectAndDontRequeueException("Evenement Intervention vide");
        }
        final InterventionStatutEvent evenement;
        try {
            evenement = objectMapper.readValue(message, InterventionStatutEvent.class);
        } catch (JsonProcessingException exception) {
            throw new AmqpRejectAndDontRequeueException("Evenement Intervention JSON invalide", exception);
        }
        if (evenement == null || evenement.eventId() == null || evenement.eventId().isBlank()
                || evenement.interventionId() == null || evenement.interventionId() <= 0
                || evenement.signalementId() == null || evenement.signalementId() <= 0
                || evenement.dateEvenement() == null || evenement.nouveauStatut() == null
                || !STATUTS_INTERVENTION.contains(evenement.nouveauStatut())) {
            throw new AmqpRejectAndDontRequeueException("Evenement Intervention incomplet ou statut non pris en charge");
        }
        return evenement;
    }
}
