package tn.esprit.campusfix.event.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.event.client.RoomResourceServiceValidator;
import tn.esprit.campusfix.event.client.dto.ReservationSalleResponse;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.mapper.EvenementMapper;
import tn.esprit.campusfix.event.repository.EvenementRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires pour EvenementService avec JUnit 5 et Mockito.
 */
@ExtendWith(MockitoExtension.class)
class EvenementServiceTest {

    @Mock
    private EvenementRepository evenementRepository;

    @Mock
    private EvenementMapper evenementMapper;

    @Mock
    private RoomResourceServiceValidator roomResourceServiceValidator;

    @InjectMocks
    private EvenementService evenementService;

    private EvenementRequest request;
    private Evenement evenement;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();
        request = new EvenementRequest(
                "Conférence Tech",
                "Description conférence",
                now.plusDays(1),
                now.plusDays(2),
                101L,
                5L,
                50
        );

        evenement = new Evenement(
                1L,
                "Conférence Tech",
                "Description conférence",
                now.plusDays(1),
                now.plusDays(2),
                101L,
                5L,
                50,
                StatutEvenement.BROUILLON
        );
    }

    @Test
    @DisplayName("Doit créer l'événement au statut BROUILLON et réserver la salle quand elle est disponible")
    void creerEvenement_SalleDisponible_Succes() {
        // Given
        ReservationSalleResponse reservationMock = new ReservationSalleResponse();
        reservationMock.setId(55L);
        reservationMock.setStatut("CONFIRMEE");
        reservationMock.setEventId(1L);

        EvenementResponse responseMock = new EvenementResponse(
                1L,
                request.getTitre(),
                request.getDescription(),
                request.getDateDebut(),
                request.getDateFin(),
                request.getSalleId(),
                request.getOrganisateurId(),
                request.getCapaciteMax(),
                StatutEvenement.BROUILLON
        );

        when(evenementMapper.toEntity(request)).thenReturn(evenement);
        when(evenementRepository.save(evenement)).thenReturn(evenement);
        when(roomResourceServiceValidator.reserverSalle(evenement)).thenReturn(reservationMock);
        when(evenementMapper.toResponse(evenement)).thenReturn(responseMock);

        // When
        EvenementResponse result = evenementService.creerEvenement(request);

        // Then
        assertNotNull(result);
        assertEquals(StatutEvenement.BROUILLON, result.getStatut());
        assertEquals(101L, result.getSalleId());
        verify(evenementRepository).save(evenement);
        verify(roomResourceServiceValidator).reserverSalle(evenement);
    }

    @Test
    @DisplayName("Doit refuser la création si la salle demandée est indisponible (409)")
    void creerEvenement_SalleIndisponible_DoitLeverConflictException() {
        // Given
        when(evenementMapper.toEntity(request)).thenReturn(evenement);
        when(evenementRepository.save(evenement)).thenReturn(evenement);
        when(roomResourceServiceValidator.reserverSalle(evenement))
                .thenThrow(new ConflictException("La salle 101 n'est pas disponible sur ce créneau."));

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                evenementService.creerEvenement(request));

        assertEquals("La salle 101 n'est pas disponible sur ce créneau.", exception.getMessage());
        verify(roomResourceServiceValidator).reserverSalle(evenement);
    }

    @Test
    @DisplayName("Doit refuser la modification d'un événement au statut TERMINE ou ANNULE")
    void modifierEvenement_StatutTermine_DoitLeverConflictException() {
        // Given
        evenement.setStatut(StatutEvenement.TERMINE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                evenementService.modifierEvenement(1L, request));

        assertEquals("Impossible de modifier un événement avec le statut TERMINE", exception.getMessage());
        verify(evenementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Doit annuler l'événement et libérer les réservations de salle associées")
    void annulerEvenement_Succes_LibereSalle() {
        // Given
        evenement.setStatut(StatutEvenement.PUBLIE);
        EvenementResponse responseMock = new EvenementResponse(
                1L,
                evenement.getTitre(),
                evenement.getDescription(),
                evenement.getDateDebut(),
                evenement.getDateFin(),
                evenement.getSalleId(),
                evenement.getOrganisateurId(),
                evenement.getCapaciteMax(),
                StatutEvenement.ANNULE
        );

        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));
        when(evenementRepository.save(evenement)).thenReturn(evenement);
        when(evenementMapper.toResponse(evenement)).thenReturn(responseMock);

        // When
        EvenementResponse result = evenementService.annulerEvenement(1L);

        // Then
        assertNotNull(result);
        assertEquals(StatutEvenement.ANNULE, result.getStatut());
        verify(evenementRepository).save(evenement);
        verify(roomResourceServiceValidator).annulerReservations(1L);
    }

    @Test
    @DisplayName("Annuler un événement sans salle ne doit pas appeler Room & Resource")
    void annulerEvenement_SansSalle_AucunAppel() {
        evenement.setSalleId(null);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));
        when(evenementRepository.save(evenement)).thenReturn(evenement);

        evenementService.annulerEvenement(1L);

        assertEquals(StatutEvenement.ANNULE, evenement.getStatut());
        verify(evenementRepository).save(evenement);
        verifyNoInteractions(roomResourceServiceValidator);
    }

    @Test
    @DisplayName("Doit refuser l'annulation d'un événement déjà TERMINE")
    void annulerEvenement_StatutTermine_DoitLeverConflictException() {
        // Given
        evenement.setStatut(StatutEvenement.TERMINE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));

        // When & Then
        ConflictException exception = assertThrows(ConflictException.class, () ->
                evenementService.annulerEvenement(1L));

        assertEquals("Impossible d'annuler un événement déjà terminé.", exception.getMessage());
        verify(evenementRepository, never()).save(any());
        verify(roomResourceServiceValidator, never()).annulerReservations(any());
    }

    @Test
    @DisplayName("Modifier la salle doit remplacer la réservation, avec l'ancienne salle en référence")
    void modifierEvenement_SalleChangee_RemplaceReservation() {
        Evenement ancien = modifierAvec(202L, evenement.getDateDebut(), evenement.getDateFin());

        assertEquals(101L, ancien.getSalleId());
        assertEquals(202L, evenement.getSalleId());
    }

    @Test
    @DisplayName("Modifier les dates doit remplacer la réservation")
    void modifierEvenement_DatesChangees_RemplaceReservation() {
        LocalDateTime ancienDebut = evenement.getDateDebut();
        Evenement ancien = modifierAvec(101L, ancienDebut.plusDays(7), evenement.getDateFin().plusDays(7));

        assertEquals(ancienDebut, ancien.getDateDebut());
    }

    @Test
    @DisplayName("Modifier seulement le titre ne doit pas appeler Room & Resource")
    void modifierEvenement_TitreSeul_ReservationInchangee() {
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));
        when(evenementRepository.save(evenement)).thenReturn(evenement);
        doAnswer(invocation -> {
            evenement.setTitre("Nouveau titre");
            return null;
        }).when(evenementMapper).updateEntityFromRequest(evenement, request);

        evenementService.modifierEvenement(1L, request);

        verifyNoInteractions(roomResourceServiceValidator);
    }

    @Test
    @DisplayName("Supprimer un événement doit libérer sa salle")
    void supprimerEvenement_AvecSalle_LibereSalle() {
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));

        evenementService.supprimerEvenement(1L);

        verify(evenementRepository).delete(evenement);
        verify(roomResourceServiceValidator).annulerReservations(1L);
    }

    @Test
    @DisplayName("Supprimer un événement sans salle ne doit pas appeler Room & Resource")
    void supprimerEvenement_SansSalle_AucunAppel() {
        evenement.setSalleId(null);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));

        evenementService.supprimerEvenement(1L);

        verify(evenementRepository).delete(evenement);
        verifyNoInteractions(roomResourceServiceValidator);
    }

    /** Lance une modification et renvoie l'ancien état transmis au remplacement de la réservation. */
    private Evenement modifierAvec(Long salleId, LocalDateTime debut, LocalDateTime fin) {
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(evenement));
        when(evenementRepository.save(evenement)).thenReturn(evenement);
        doAnswer(invocation -> {
            evenement.setSalleId(salleId);
            evenement.setDateDebut(debut);
            evenement.setDateFin(fin);
            return null;
        }).when(evenementMapper).updateEntityFromRequest(evenement, request);

        evenementService.modifierEvenement(1L, request);

        ArgumentCaptor<Evenement> ancien = ArgumentCaptor.forClass(Evenement.class);
        verify(roomResourceServiceValidator).remplacerReservation(ancien.capture(), same(evenement));
        return ancien.getValue();
    }
}
