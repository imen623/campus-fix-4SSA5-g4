package tn.esprit.campusfix.event.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.event.dto.ParticipationRequest;
import tn.esprit.campusfix.event.dto.ParticipationResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.Participation;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.entity.StatutParticipation;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.mapper.ParticipationMapper;
import tn.esprit.campusfix.event.messaging.EventMessageProducer;
import tn.esprit.campusfix.event.repository.EvenementRepository;
import tn.esprit.campusfix.event.repository.ParticipationRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires pour ParticipationService avec JUnit 5 et Mockito.
 */
@ExtendWith(MockitoExtension.class)
class ParticipationServiceTest {

    @Mock
    private ParticipationRepository participationRepository;

    @Mock
    private EvenementRepository evenementRepository;

    @Mock
    private ParticipationMapper participationMapper;

    @Mock
    private EventMessageProducer eventMessageProducer;

    @InjectMocks
    private ParticipationService participationService;

    private Evenement evenementPublie;
    private Evenement evenementBrouillon;
    private ParticipationRequest request;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();

        evenementPublie = new Evenement(
                1L,
                "Hackathon Campus-Fix",
                "Description test",
                now.plusDays(1),
                now.plusDays(2),
                10L,
                101L,
                5L,
                2, // Capacité maximale de 2 places
                StatutEvenement.PUBLIE
        );

        evenementBrouillon = new Evenement(
                2L,
                "Événement Brouillon",
                "Description test",
                now.plusDays(1),
                now.plusDays(2),
                10L,
                101L,
                5L,
                10,
                StatutEvenement.BROUILLON
        );

        request = new ParticipationRequest(100L); // Utilisateur ID 100
    }

    @Test
    @DisplayName("Doit refuser l'inscription si l'événement n'est pas au statut PUBLIE")
    void inscrire_EvenementNonPublie_DoitLeverConflictException() {
        // Given
        when(evenementRepository.findById(2L)).thenReturn(Optional.of(evenementBrouillon));

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                participationService.inscrire(2L, request));

        assertEquals("Impossible de s'inscrire : l'événement n'est pas au statut PUBLIE (statut actuel : BROUILLON)", exception.getMessage());
        verify(participationRepository, never()).save(any());
        verify(eventMessageProducer, never()).envoyerEventRegistrationCreated(any());
    }

    @Test
    @DisplayName("Doit refuser l'inscription si la capacité maximale de l'événement est atteinte")
    void inscrire_CapaciteAtteinte_DoitLeverConflictException() {
        // Given
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenementPublie));
        when(participationRepository.findByEvenementIdAndUtilisateurId(1L, 100L)).thenReturn(Optional.empty());
        // Capacité maximale = 2, le nombre actuel d'inscrits = 2
        when(participationRepository.countByEvenementIdAndStatut(1L, StatutParticipation.INSCRIT)).thenReturn(2L);

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                participationService.inscrire(1L, request));

        assertEquals("La capacité maximale de l'événement (2 places) est atteinte.", exception.getMessage());
        verify(participationRepository, never()).save(any());
        verify(eventMessageProducer, never()).envoyerEventRegistrationCreated(any());
    }

    @Test
    @DisplayName("Doit refuser la double inscription d'un même utilisateur")
    void inscrire_DoubleInscription_DoitLeverConflictException() {
        // Given
        Participation participationExistante = new Participation(
                50L,
                1L,
                100L,
                LocalDateTime.now().minusHours(1),
                StatutParticipation.INSCRIT
        );

        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenementPublie));
        when(participationRepository.findByEvenementIdAndUtilisateurId(1L, 100L)).thenReturn(Optional.of(participationExistante));

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                participationService.inscrire(1L, request));

        assertEquals("L'utilisateur 100 est déjà inscrit à cet événement.", exception.getMessage());
        verify(participationRepository, never()).save(any());
        verify(eventMessageProducer, never()).envoyerEventRegistrationCreated(any());
    }

    @Test
    @DisplayName("Doit inscrire l'utilisateur avec succès quand toutes les conditions sont remplies")
    void inscrire_CasNominal_Succes() {
        // Given
        Participation nouvelleParticipation = new Participation(
                null,
                1L,
                100L,
                LocalDateTime.now(),
                StatutParticipation.INSCRIT
        );
        Participation participationSauvegardee = new Participation(
                10L,
                1L,
                100L,
                nouvelleParticipation.getDateParticipation(),
                StatutParticipation.INSCRIT
        );
        ParticipationResponse responseMock = new ParticipationResponse(
                10L,
                1L,
                100L,
                nouvelleParticipation.getDateParticipation(),
                StatutParticipation.INSCRIT
        );

        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenementPublie));
        when(participationRepository.findByEvenementIdAndUtilisateurId(1L, 100L)).thenReturn(Optional.empty());
        when(participationRepository.countByEvenementIdAndStatut(1L, StatutParticipation.INSCRIT)).thenReturn(1L);
        when(participationMapper.toEntity(request, 1L)).thenReturn(nouvelleParticipation);
        when(participationRepository.save(nouvelleParticipation)).thenReturn(participationSauvegardee);
        when(participationMapper.toResponse(participationSauvegardee)).thenReturn(responseMock);

        // When
        ParticipationResponse result = participationService.inscrire(1L, request);

        // Then
        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals(100L, result.getUtilisateurId());
        assertEquals(StatutParticipation.INSCRIT, result.getStatut());
        verify(participationRepository).save(nouvelleParticipation);
        verify(eventMessageProducer).envoyerEventRegistrationCreated(any());
    }
}
