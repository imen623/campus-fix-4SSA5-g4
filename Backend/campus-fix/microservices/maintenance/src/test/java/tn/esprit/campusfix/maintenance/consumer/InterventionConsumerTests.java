package tn.esprit.campusfix.maintenance.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.dao.DataAccessResourceFailureException;
import tn.esprit.campusfix.maintenance.dto.InterventionStatutEvent;
import tn.esprit.campusfix.maintenance.entity.Ticket;
import tn.esprit.campusfix.maintenance.enums.StatutTicket;
import tn.esprit.campusfix.maintenance.repository.TicketRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterventionConsumerTests {

    private final ObjectMapper objectMapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();

    @Mock
    private TicketRepository ticketRepository;

    private InterventionConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new InterventionConsumer(ticketRepository, objectMapper);
    }

    @ParameterizedTest
    @CsvSource({"EN_COURS,AFFECTE,EN_COURS", "TERMINEE,EN_COURS,RESOLU", "ANNULEE,EN_COURS,AFFECTE"})
    void updatesOnlyStatusOfReferencedTicket(String statutIntervention, StatutTicket ancien, StatutTicket attendu)
            throws Exception {
        Ticket ticket = ticket(ancien);

        consumer.recevoirChangementStatut(message(statutIntervention));

        assertThat(ticket.getStatut()).isEqualTo(attendu);
        assertThat(ticket.getTitre()).isEqualTo("Projecteur en panne");
        assertThat(ticket.getIdTechnicienAssigne()).isEqualTo(7L);
        assertThat(ticket.getIdRessourceConcernee()).isEqualTo(12L);
        verify(ticketRepository).findById(42L);
        verify(ticketRepository).save(ticket);
    }

    @Test
    void cancelledInterventionReopensUnassignedTicket() throws Exception {
        Ticket ticket = ticket(StatutTicket.EN_COURS);
        ticket.setIdTechnicienAssigne(null);

        consumer.recevoirChangementStatut(message("ANNULEE"));

        assertThat(ticket.getStatut()).isEqualTo(StatutTicket.OUVERT);
        verify(ticketRepository).save(ticket);
    }

    @ParameterizedTest
    @EnumSource(value = StatutTicket.class, names = {"RESOLU", "CLOTURE", "ANNULE"})
    void preservesFinalTicketStatuses(StatutTicket statut) throws Exception {
        Ticket ticket = ticket(statut);

        consumer.recevoirChangementStatut(message("EN_COURS"));

        assertThat(ticket.getStatut()).isEqualTo(statut);
        verify(ticketRepository, never()).save(ticket);
    }

    @Test
    void repeatedStatusDoesNotSaveAgain() throws Exception {
        Ticket ticket = ticket(StatutTicket.EN_COURS);

        consumer.recevoirChangementStatut(message("EN_COURS"));

        verify(ticketRepository, never()).save(ticket);
    }

    @Test
    void acceptsJsonContractEmittedByInterventionIncludingNullPreviousStatus() {
        Ticket ticket = ticket(StatutTicket.AFFECTE);
        String payload = """
                {"eventId":"ab51e857-abed-41c7-b7bd-d41051cabaa5","interventionId":9,
                 "signalementId":42,"ancienStatut":null,"nouveauStatut":"EN_COURS",
                 "dateEvenement":"2026-12-19T01:00:00Z"}
                """;

        consumer.recevoirChangementStatut(payload);

        assertThat(ticket.getStatut()).isEqualTo(StatutTicket.EN_COURS);
        verify(ticketRepository).save(ticket);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"null", "ancienne notification texte", "{}"})
    void rejectsInvalidMessagesWithoutRequeue(String payload) {
        assertThatThrownBy(() -> consumer.recevoirChangementStatut(payload))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void rejectsMissingTicketReferenceWithoutRequeue() throws Exception {
        InterventionStatutEvent event = new InterventionStatutEvent("evt-1", 9L, null,
                "PLANIFIEE", "EN_COURS", Instant.parse("2026-12-19T01:00:00Z"));

        assertThatThrownBy(() -> consumer.recevoirChangementStatut(objectMapper.writeValueAsString(event)))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void rejectsUnsupportedStatusWithoutRequeue() throws Exception {
        assertThatThrownBy(() -> consumer.recevoirChangementStatut(message("PLANIFIEE")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verifyNoInteractions(ticketRepository);
    }

    @Test
    void rejectsUnknownTicketWithoutCreatingOne() throws Exception {
        when(ticketRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> consumer.recevoirChangementStatut(message("EN_COURS")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class).hasMessageContaining("42");
        verify(ticketRepository).findById(42L);
    }

    @Test
    void propagatesDatabaseFailureToPreventAcknowledgement() throws Exception {
        Ticket ticket = ticket(StatutTicket.AFFECTE);
        when(ticketRepository.save(ticket)).thenThrow(new DataAccessResourceFailureException("Base indisponible"));

        assertThatThrownBy(() -> consumer.recevoirChangementStatut(message("EN_COURS")))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    private Ticket ticket(StatutTicket statut) {
        Ticket ticket = new Ticket();
        ticket.setIdTicket(42L);
        ticket.setTitre("Projecteur en panne");
        ticket.setStatut(statut);
        ticket.setIdTechnicienAssigne(7L);
        ticket.setIdRessourceConcernee(12L);
        when(ticketRepository.findById(42L)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    private String message(String statut) throws Exception {
        return objectMapper.writeValueAsString(new InterventionStatutEvent(
                "ab51e857-abed-41c7-b7bd-d41051cabaa5", 9L, 42L, "PLANIFIEE", statut,
                Instant.parse("2026-12-19T01:00:00Z")));
    }
}
