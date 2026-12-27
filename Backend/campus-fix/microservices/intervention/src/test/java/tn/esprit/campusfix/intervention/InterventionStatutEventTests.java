package tn.esprit.campusfix.intervention;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.event.InterventionStatutEvent;
import tn.esprit.campusfix.intervention.repository.InterventionRepository;
import tn.esprit.campusfix.intervention.service.InterventionService;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@SpringBootTest
@ActiveProfiles("test")
class InterventionStatutEventTests {

    @Autowired
    private InterventionService service;

    @Autowired
    private InterventionRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void resetDatabaseAndPublisher() {
        repository.deleteAll();
        clearInvocations(rabbitTemplate);
    }

    @Test
    void plannedCreationDoesNotPublishGenericNotification() {
        Intervention saved = service.addIntervention(intervention());

        assertThat(repository.findById(saved.getId())).isPresent();
        verifyNoInteractions(rabbitTemplate);
    }

    @ParameterizedTest
    @EnumSource(value = StatutIntervention.class, names = {"EN_COURS", "TERMINEE", "ANNULEE"})
    void patchPublishesCommittedStatusAndSignalementReference(StatutIntervention statut) {
        Intervention saved = service.addIntervention(intervention());

        service.changerStatut(saved.getId(), statut);

        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(statut);
        assertEvent(saved.getId(), 42L, StatutIntervention.PLANIFIEE, statut);
    }

    @ParameterizedTest
    @EnumSource(value = StatutIntervention.class, names = {"EN_COURS", "TERMINEE", "ANNULEE"})
    void putPublishesOldAndNewStatuses(StatutIntervention statut) {
        Intervention saved = service.addIntervention(intervention());
        Intervention update = intervention();
        update.setStatut(statut);

        service.modifyIntervention(saved.getId(), update);

        assertEvent(saved.getId(), 42L, StatutIntervention.PLANIFIEE, statut);
    }

    @Test
    void creatingAlreadyStartedInterventionPublishesItsInitialStatus() {
        Intervention value = intervention();
        value.setStatut(StatutIntervention.EN_COURS);

        Intervention saved = service.addIntervention(value);

        assertEvent(saved.getId(), 42L, null, StatutIntervention.EN_COURS);
    }

    @Test
    void repeatingSameStatusDoesNotPublishAgain() {
        Intervention saved = service.addIntervention(intervention());
        service.changerStatut(saved.getId(), StatutIntervention.EN_COURS);
        clearInvocations(rabbitTemplate);

        service.changerStatut(saved.getId(), StatutIntervention.EN_COURS);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void changingDescriptionWithoutChangingStatusDoesNotPublish() {
        Intervention saved = service.addIntervention(intervention());
        Intervention update = intervention();
        update.setDescription("Description corrigee");

        service.modifyIntervention(saved.getId(), update);

        assertThat(repository.findById(saved.getId()).orElseThrow().getDescription()).isEqualTo("Description corrigee");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void returningToPlannedStatusDoesNotPublishAnUnselectedEvent() {
        Intervention saved = service.addIntervention(intervention());
        service.changerStatut(saved.getId(), StatutIntervention.EN_COURS);
        clearInvocations(rabbitTemplate);

        service.changerStatut(saved.getId(), StatutIntervention.PLANIFIEE);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void waitsUntilEnclosingTransactionCommits() {
        Intervention saved = service.addIntervention(intervention());

        new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            service.changerStatut(saved.getId(), StatutIntervention.TERMINEE);
            verifyNoInteractions(rabbitTemplate);
        });

        assertEvent(saved.getId(), 42L, StatutIntervention.PLANIFIEE, StatutIntervention.TERMINEE);
    }

    @Test
    void rollbackDoesNotPublishAnEventOrPersistStatus() {
        Intervention saved = service.addIntervention(intervention());

        new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            service.changerStatut(saved.getId(), StatutIntervention.TERMINEE);
            transaction.setRollbackOnly();
        });

        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void databaseRejectionAtCommitDoesNotPublishPendingEvent() {
        Intervention saved = service.addIntervention(intervention());
        Intervention invalid = intervention();
        invalid.setStatut(StatutIntervention.TERMINEE);
        invalid.setSignalementId(null);

        assertThatThrownBy(() -> service.modifyIntervention(saved.getId(), invalid))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void invalidDatesDoNotPublishOrChangeStatus() {
        Intervention saved = service.addIntervention(intervention());
        Intervention invalid = intervention();
        invalid.setStatut(StatutIntervention.ANNULEE);
        invalid.setDateDebut(LocalDateTime.of(2027, 1, 10, 12, 0));
        invalid.setDateFin(LocalDateTime.of(2027, 1, 10, 11, 0));

        assertThatThrownBy(() -> service.modifyIntervention(saved.getId(), invalid))
                .isInstanceOf(ResponseStatusException.class);

        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void brokerFailureCannotUndoAlreadyCommittedStatus() {
        Intervention saved = service.addIntervention(intervention());
        doThrow(new AmqpException("Broker indisponible pendant le test"))
                .when(rabbitTemplate).convertAndSend(eq("interventionQueue"), anyString());

        Intervention changed = service.changerStatut(saved.getId(), StatutIntervention.EN_COURS);

        assertThat(changed.getStatut()).isEqualTo(StatutIntervention.EN_COURS);
        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(StatutIntervention.EN_COURS);
        assertEvent(saved.getId(), 42L, StatutIntervention.PLANIFIEE, StatutIntervention.EN_COURS);
    }

    private void assertEvent(Long interventionId, Long signalementId,
            StatutIntervention ancienStatut, StatutIntervention nouveauStatut) {
        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("interventionQueue"), payload.capture());
        verifyNoMoreInteractions(rabbitTemplate);
        InterventionStatutEvent event = jsonMapper.readValue(payload.getValue(), InterventionStatutEvent.class);
        assertThat(UUID.fromString(event.eventId())).isNotNull();
        assertThat(event.interventionId()).isEqualTo(interventionId);
        assertThat(event.signalementId()).isEqualTo(signalementId);
        assertThat(event.ancienStatut()).isEqualTo(ancienStatut);
        assertThat(event.nouveauStatut()).isEqualTo(nouveauStatut);
        assertThat(event.dateEvenement()).isNotNull().isBeforeOrEqualTo(Instant.now());
    }

    private Intervention intervention() {
        Intervention intervention = new Intervention();
        intervention.setDescription("Reparer le projecteur de la salle A12");
        intervention.setDatePlanifiee(LocalDateTime.of(2027, 1, 10, 10, 0));
        intervention.setSignalementId(42L);
        intervention.setEquipementId(1L);
        intervention.setDemandeurId(1L);
        intervention.setTechnicienAffecteId(1L);
        return intervention;
    }
}
