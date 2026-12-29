package tn.esprit.campusfix.trainingworkshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.trainingworkshop.client.ExternalEventDto;
import tn.esprit.campusfix.trainingworkshop.client.ExternalRoomDto;
import tn.esprit.campusfix.trainingworkshop.client.ExternalUserDto;
import tn.esprit.campusfix.trainingworkshop.client.IntegrationService;
import tn.esprit.campusfix.trainingworkshop.dto.SessionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.SessionResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatsResponse;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.ModeSession;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.repository.FormationRepository;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.PresenceRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@ExtendWith(MockitoExtension.class)
class SessionServiceImplTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private FormationRepository formationRepository;

    @Mock
    private InscriptionRepository inscriptionRepository;

    @Mock
    private PresenceRepository presenceRepository;

    @Mock
    private IntegrationService integrationService;

    @InjectMocks
    private SessionServiceImpl sessionService;

    private Formation formation;

    @BeforeEach
    void setUp() {
        formation = new Formation();
        formation.setId(1L);
        formation.setTitre("Spring Boot");
    }

    @Test
    void createSession_resolvesFormateurNameAndDefaultsToPlanifiee() {
        LocalDate start = LocalDate.now().plusDays(1);
        SessionRequest request = new SessionRequest(
                1L,
                start,
                start.plusDays(1),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                10L,
                null,
                101L,
                2L,
                ModeSession.PRESENTIEL,
                15,
                null
        );
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation));
        when(integrationService.getUser(10L))
                .thenReturn(new ExternalUserDto(10L, "u10", "Amira", "Mansouri", "a@esprit.tn", "FORMATEUR"));
        when(integrationService.getRoom(101L))
                .thenReturn(new ExternalRoomDto(101L, "Salle 101", 30, "Bloc A"));
        when(integrationService.getEvent(2L))
                .thenReturn(new ExternalEventDto(2L, "Workshop Day", "PUBLIE"));
        when(sessionRepository.save(any(Session.class))).thenAnswer(inv -> {
            Session saved = inv.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        SessionResponse response = sessionService.createSession(request);

        assertEquals(5L, response.getId());
        assertEquals("Amira Mansouri", response.getFormateurNom());
        assertEquals(StatutSession.PLANIFIEE, response.getStatut());
        verify(integrationService).getRoom(101L);
        verify(integrationService).getEvent(2L);
    }

    @Test
    void createSession_whenDateFinBeforeDateDebut_throwsBusinessValidationException() {
        LocalDate start = LocalDate.now().plusDays(5);
        SessionRequest request = new SessionRequest(
                1L,
                start,
                start.minusDays(1),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                10L,
                "Amira",
                101L,
                null,
                ModeSession.PRESENTIEL,
                10,
                StatutSession.OUVERTE
        );
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation));

        assertThrows(BusinessValidationException.class, () -> sessionService.createSession(request));
    }

    @Test
    void createSession_whenSameDayAndHeureFinNotAfterHeureDebut_throwsBusinessValidationException() {
        LocalDate day = LocalDate.now().plusDays(2);
        SessionRequest request = new SessionRequest(
                1L,
                day,
                day,
                LocalTime.of(14, 0),
                LocalTime.of(14, 0),
                10L,
                "Amira",
                101L,
                null,
                ModeSession.EN_LIGNE,
                10,
                StatutSession.OUVERTE
        );
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation));

        assertThrows(BusinessValidationException.class, () -> sessionService.createSession(request));
    }

    @Test
    void updateSession_whenCapacityBelowRegisteredCount_throwsBusinessValidationException() {
        Session existing = new Session();
        existing.setId(7L);
        existing.setFormation(formation);
        existing.setNbInscrits(8);
        existing.setCapaciteMax(10);
        existing.setStatut(StatutSession.OUVERTE);

        LocalDate start = LocalDate.now().plusDays(3);
        SessionRequest request = new SessionRequest(
                1L,
                start,
                start.plusDays(1),
                LocalTime.of(9, 0),
                LocalTime.of(12, 0),
                10L,
                "Amira",
                101L,
                null,
                ModeSession.PRESENTIEL,
                5,
                StatutSession.OUVERTE
        );
        when(sessionRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(formationRepository.findById(1L)).thenReturn(Optional.of(formation));

        assertThrows(BusinessValidationException.class, () -> sessionService.updateSession(7L, request));
    }

    @Test
    void getSessionStats_calculatesFillAndAttendanceRates() {
        Session session = new Session();
        session.setId(1L);
        session.setCapaciteMax(10);
        session.setNbInscrits(5);

        Presence p1 = new Presence(1L, null, LocalDate.now(), StatutPresence.PRESENT, null);
        Presence p2 = new Presence(2L, null, LocalDate.now(), StatutPresence.RETARD, null);
        Presence p3 = new Presence(3L, null, LocalDate.now(), StatutPresence.ABSENT, null);
        Presence p4 = new Presence(4L, null, LocalDate.now(), StatutPresence.EXCUSE, null);

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(inscriptionRepository.countBySessionIdAndStatut(1L, StatutInscription.LISTE_ATTENTE)).thenReturn(2L);
        when(presenceRepository.findByInscriptionSessionIdOrderByDateSeanceAscIdAsc(1L))
                .thenReturn(List.of(p1, p2, p3, p4));

        SessionStatsResponse stats = sessionService.getSessionStats(1L);

        assertEquals(50.0, stats.getTauxRemplissage());
        assertEquals(2L, stats.getNbListeAttente());
        assertEquals(4L, stats.getTotalPresences());
        assertEquals(50.0, stats.getTauxPresence());
    }
}
