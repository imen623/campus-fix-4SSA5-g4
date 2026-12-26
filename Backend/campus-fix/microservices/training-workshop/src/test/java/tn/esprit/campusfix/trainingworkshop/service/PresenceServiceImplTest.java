package tn.esprit.campusfix.trainingworkshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceRequest;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceResponse;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;
import tn.esprit.campusfix.trainingworkshop.exception.BusinessValidationException;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.PresenceRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@ExtendWith(MockitoExtension.class)
class PresenceServiceImplTest {

    @Mock
    private PresenceRepository presenceRepository;

    @Mock
    private InscriptionRepository inscriptionRepository;

    @Mock
    private SessionRepository sessionRepository;

    @InjectMocks
    private PresenceServiceImpl presenceService;

    private Session session;
    private Inscription inscription;

    @BeforeEach
    void setUp() {
        session = new Session();
        session.setId(1L);
        session.setDateDebut(LocalDate.of(2026, 12, 10));
        session.setDateFin(LocalDate.of(2026, 12, 12));

        inscription = new Inscription(1L, session, 50L, LocalDateTime.now(), StatutInscription.CONFIRMEE, List.of());
    }

    @Test
    void createPresence_whenConfirmedAndDateWithinSession_savesPresence() {
        LocalDate date = LocalDate.of(2026, 12, 11);
        PresenceRequest request = new PresenceRequest(1L, date, StatutPresence.PRESENT, "  Actif  ");

        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(inscription));
        when(presenceRepository.existsByInscriptionIdAndDateSeance(1L, date)).thenReturn(false);
        when(presenceRepository.save(any(Presence.class))).thenAnswer(inv -> {
            Presence p = inv.getArgument(0);
            p.setId(9L);
            return p;
        });

        PresenceResponse response = presenceService.createPresence(request);

        assertEquals(9L, response.getId());
        assertEquals(StatutPresence.PRESENT, response.getStatut());
        assertEquals("Actif", response.getRemarque());
    }

    @Test
    void createPresence_whenInscriptionNotConfirmed_throwsBusinessValidationException() {
        inscription.setStatut(StatutInscription.LISTE_ATTENTE);
        PresenceRequest request = new PresenceRequest(1L, LocalDate.of(2026, 12, 11), StatutPresence.PRESENT, null);
        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(inscription));

        assertThrows(BusinessValidationException.class, () -> presenceService.createPresence(request));
    }

    @Test
    void createPresence_whenDateOutsideSessionRange_throwsBusinessValidationException() {
        PresenceRequest request = new PresenceRequest(1L, LocalDate.of(2026, 12, 20), StatutPresence.PRESENT, null);
        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(inscription));

        assertThrows(BusinessValidationException.class, () -> presenceService.createPresence(request));
    }

    @Test
    void createPresence_whenDuplicateDate_throwsConflictException() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        PresenceRequest request = new PresenceRequest(1L, date, StatutPresence.ABSENT, null);
        when(inscriptionRepository.findById(1L)).thenReturn(Optional.of(inscription));
        when(presenceRepository.existsByInscriptionIdAndDateSeance(1L, date)).thenReturn(true);

        assertThrows(ConflictException.class, () -> presenceService.createPresence(request));
    }

    @Test
    void getPresenceById_andDeletePresence_workAndThrowWhenMissing() {
        Presence presence = new Presence(4L, inscription, LocalDate.of(2026, 12, 10), StatutPresence.PRESENT, null);
        when(presenceRepository.findById(4L)).thenReturn(Optional.of(presence));
        when(presenceRepository.findById(99L)).thenReturn(Optional.empty());

        PresenceResponse found = presenceService.getPresenceById(4L);
        assertEquals(4L, found.getId());

        presenceService.deletePresence(4L);
        verify(presenceRepository).delete(presence);

        assertThrows(ResourceNotFoundException.class, () -> presenceService.deletePresence(99L));
    }
}
