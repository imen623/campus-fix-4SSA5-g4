package tn.esprit.campusfix.trainingworkshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.trainingworkshop.client.ExternalUserDto;
import tn.esprit.campusfix.trainingworkshop.client.IntegrationService;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionResponse;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.ModeSession;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.messaging.TrainingEventProducer;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@ExtendWith(MockitoExtension.class)
class InscriptionServiceImplTest {

    @Mock
    private InscriptionRepository inscriptionRepository;

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private IntegrationService integrationService;

    @Mock
    private TrainingEventProducer trainingEventProducer;

    @InjectMocks
    private InscriptionServiceImpl inscriptionService;

    private Session session;

    @BeforeEach
    void setUp() {
        Formation formation = new Formation();
        formation.setId(1L);
        formation.setTitre("Spring Cloud");
        formation.setCategorie(CategorieFormation.OUTILS);
        formation.setNiveau(NiveauFormation.INTERMEDIAIRE);
        formation.setDureeHeures(12);
        formation.setStatut(StatutFormation.ACTIVE);

        session = new Session();
        session.setId(10L);
        session.setFormation(formation);
        session.setDateDebut(LocalDate.now().plusDays(1));
        session.setDateFin(LocalDate.now().plusDays(2));
        session.setHeureDebut(LocalTime.of(9, 0));
        session.setHeureFin(LocalTime.of(12, 0));
        session.setFormateurId(20L);
        session.setFormateurNom("Formateur Test");
        session.setSalleId(101L);
        session.setMode(ModeSession.PRESENTIEL);
        session.setCapaciteMax(2);
        session.setNbInscrits(1);
        session.setStatut(StatutSession.OUVERTE);
    }

    @Test
    void createInscription_whenCapacityAvailable_confirmsAndMarksSessionCompleteWhenFull() {
        InscriptionRequest request = new InscriptionRequest(10L, 5L);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(inscriptionRepository.findBySessionIdAndUserId(10L, 5L)).thenReturn(Optional.empty());
        when(integrationService.getUser(5L)).thenReturn(new ExternalUserDto());
        when(sessionRepository.save(any(Session.class))).thenAnswer(inv -> inv.getArgument(0));
        when(inscriptionRepository.save(any(Inscription.class))).thenAnswer(inv -> {
            Inscription saved = inv.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        InscriptionResponse response = inscriptionService.createInscription(request);

        assertEquals(StatutInscription.CONFIRMEE, response.getStatut());
        assertEquals(2, session.getNbInscrits());
        assertEquals(StatutSession.COMPLETE, session.getStatut());
        verify(trainingEventProducer).publishInscriptionCreated(any(Inscription.class));
    }

    @Test
    void createInscription_whenSessionFull_putsUserOnWaitingListAndSetsSessionComplete() {
        session.setNbInscrits(2);
        session.setCapaciteMax(2);
        session.setStatut(StatutSession.OUVERTE);

        InscriptionRequest request = new InscriptionRequest(10L, 6L);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(inscriptionRepository.findBySessionIdAndUserId(10L, 6L)).thenReturn(Optional.empty());
        when(integrationService.getUser(6L)).thenReturn(new ExternalUserDto());
        when(sessionRepository.save(any(Session.class))).thenAnswer(inv -> inv.getArgument(0));
        when(inscriptionRepository.save(any(Inscription.class))).thenAnswer(inv -> {
            Inscription saved = inv.getArgument(0);
            saved.setId(101L);
            return saved;
        });

        InscriptionResponse response = inscriptionService.createInscription(request);

        assertEquals(StatutInscription.LISTE_ATTENTE, response.getStatut());
        assertEquals(2, session.getNbInscrits());
        assertEquals(StatutSession.COMPLETE, session.getStatut());
    }

    @Test
    void createInscription_whenAlreadyRegistered_throwsConflictException() {
        Inscription existing = new Inscription(50L, session, 5L, LocalDateTime.now(), StatutInscription.CONFIRMEE, List.of());
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(inscriptionRepository.findBySessionIdAndUserId(10L, 5L)).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class,
                () -> inscriptionService.createInscription(new InscriptionRequest(10L, 5L)));
    }

    @Test
    void createInscription_whenSessionCancelledOrFinished_throwsBusinessValidationException() {
        session.setStatut(StatutSession.ANNULEE);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        assertThrows(BusinessValidationException.class,
                () -> inscriptionService.createInscription(new InscriptionRequest(10L, 5L)));

        session.setStatut(StatutSession.TERMINEE);
        assertThrows(BusinessValidationException.class,
                () -> inscriptionService.createInscription(new InscriptionRequest(10L, 5L)));
    }

    @Test
    void cancelInscription_whenConfirmedAndWaitingListExists_promotesOldestWaitingInscription() {
        session.setNbInscrits(2);
        session.setCapaciteMax(2);
        session.setStatut(StatutSession.COMPLETE);

        Inscription confirmed = new Inscription(1L, session, 5L, LocalDateTime.now().minusDays(2), StatutInscription.CONFIRMEE, List.of());
        Inscription waiting = new Inscription(2L, session, 6L, LocalDateTime.now().minusDays(1), StatutInscription.LISTE_ATTENTE, List.of());

        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(confirmed));
        when(inscriptionRepository.findFirstBySessionIdAndStatutOrderByDateInscriptionAscIdAsc(
                10L, StatutInscription.LISTE_ATTENTE)).thenReturn(Optional.of(waiting));

        inscriptionService.cancelInscription(1L);

        assertEquals(StatutInscription.ANNULEE, confirmed.getStatut());
        assertEquals(StatutInscription.CONFIRMEE, waiting.getStatut());
        assertEquals(2, session.getNbInscrits());
        assertEquals(StatutSession.COMPLETE, session.getStatut());
        verify(inscriptionRepository).save(waiting);
        verify(trainingEventProducer).publishInscriptionCancelled(confirmed);
        verify(trainingEventProducer).publishInscriptionPromoted(waiting);
    }

    @Test
    void cancelInscription_whenConfirmedAndNoWaitingList_decrementsCountAndReopensSession() {
        session.setNbInscrits(2);
        session.setCapaciteMax(2);
        session.setStatut(StatutSession.COMPLETE);

        Inscription confirmed = new Inscription(1L, session, 5L, LocalDateTime.now().minusDays(1), StatutInscription.CONFIRMEE, List.of());

        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(confirmed));
        when(inscriptionRepository.findFirstBySessionIdAndStatutOrderByDateInscriptionAscIdAsc(
                10L, StatutInscription.LISTE_ATTENTE)).thenReturn(Optional.empty());

        inscriptionService.cancelInscription(1L);

        assertEquals(StatutInscription.ANNULEE, confirmed.getStatut());
        assertEquals(1, session.getNbInscrits());
        assertEquals(StatutSession.OUVERTE, session.getStatut());
        verify(sessionRepository).save(session);
    }
}
