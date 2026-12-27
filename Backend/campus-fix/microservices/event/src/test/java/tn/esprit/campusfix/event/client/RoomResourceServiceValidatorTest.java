package tn.esprit.campusfix.event.client;

import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.event.client.dto.ReservationSalleRequest;
import tn.esprit.campusfix.event.client.dto.ReservationSalleResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ServiceUnavailableException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests du remplacement et de l'annulation des réservations de salle.
 */
@ExtendWith(MockitoExtension.class)
class RoomResourceServiceValidatorTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2030, 1, 10, 10, 0);

    @Mock
    private RoomResourceClient client;

    @Test
    @DisplayName("Nouvelle salle : réservée avant de libérer l'ancienne")
    void nouvelleSalle_ReserveePuisAncienneLiberee() {
        when(client.reservationsParEvenement(1L)).thenReturn(
                List.of(reservation(50L, "CONFIRMEE"), reservation(49L, "ANNULEE")));
        when(client.verifierDisponibilite(anyLong(), anyString(), anyString())).thenReturn(true);
        when(client.creerReservation(any())).thenReturn(reservation(51L, "EN_ATTENTE"));

        validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(2L, DEBUT));

        InOrder ordre = inOrder(client);
        ordre.verify(client).creerReservation(any());
        ordre.verify(client).annulerReservation(50L);
        verify(client, never()).annulerReservation(49L);
    }

    @Test
    @DisplayName("Nouvelle salle refusée : l'ancienne réservation est conservée")
    void nouvelleSalleRefusee_AncienneConservee() {
        when(client.reservationsParEvenement(1L)).thenReturn(List.of(reservation(50L, "CONFIRMEE")));
        when(client.verifierDisponibilite(anyLong(), anyString(), anyString())).thenReturn(false);

        assertThrows(ConflictException.class, () ->
                validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(2L, DEBUT)));

        verify(client, never()).annulerReservation(anyLong());
    }

    @Test
    @DisplayName("Même salle, créneau qui chevauche sa réservation confirmée : libérée d'abord")
    void memeSalleChevauchement_LibereeAvant() {
        when(client.reservationsParEvenement(1L)).thenReturn(List.of(reservation(50L, "CONFIRMEE")));
        when(client.verifierDisponibilite(anyLong(), anyString(), anyString())).thenReturn(true);
        when(client.creerReservation(any())).thenReturn(reservation(51L, "EN_ATTENTE"));

        validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(1L, DEBUT.plusHours(1)));

        InOrder ordre = inOrder(client);
        ordre.verify(client).annulerReservation(50L);
        ordre.verify(client).creerReservation(any());
    }

    @Test
    @DisplayName("Même salle, nouveau créneau refusé : l'ancien créneau est réservé de nouveau")
    void memeSalleRefusee_AncienCreneauRestaure() {
        when(client.reservationsParEvenement(1L)).thenReturn(List.of(reservation(50L, "CONFIRMEE")));
        when(client.verifierDisponibilite(anyLong(), anyString(), anyString())).thenReturn(false, true);
        when(client.creerReservation(any())).thenReturn(reservation(52L, "EN_ATTENTE"));

        assertThrows(ConflictException.class, () -> validator(true)
                .remplacerReservation(evenement(1L, DEBUT), evenement(1L, DEBUT.plusHours(1))));

        ArgumentCaptor<ReservationSalleRequest> restauree = ArgumentCaptor.forClass(ReservationSalleRequest.class);
        verify(client).creerReservation(restauree.capture());
        assertEquals(DEBUT, restauree.getValue().getDateDebut());
        assertEquals(Set.of(1L), restauree.getValue().getRessourceIds());
    }

    @Test
    @DisplayName("Ancienne réservation impossible à annuler : la nouvelle est retirée")
    void annulationImpossible_NouvelleRetiree() {
        when(client.reservationsParEvenement(1L)).thenReturn(List.of(reservation(50L, "EN_ATTENTE")));
        when(client.verifierDisponibilite(anyLong(), anyString(), anyString())).thenReturn(true);
        when(client.creerReservation(any())).thenReturn(reservation(51L, "EN_ATTENTE"));
        FeignException panne = mock(FeignException.class);
        when(panne.status()).thenReturn(500);
        doThrow(panne).when(client).annulerReservation(50L);

        assertThrows(ServiceUnavailableException.class, () ->
                validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(2L, DEBUT)));

        verify(client).annulerReservation(51L);
    }

    @Test
    @DisplayName("Salle retirée de l'événement : réservation seulement annulée")
    void salleRetiree_ReservationAnnulee() {
        when(client.reservationsParEvenement(1L)).thenReturn(List.of(reservation(50L, "CONFIRMEE")));

        validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(null, DEBUT));

        verify(client).annulerReservation(50L);
        verify(client, never()).creerReservation(any());
    }

    @Test
    @DisplayName("Room & Resource arrêté : 503 pour la modification et la suppression")
    void serviceArrete_503() {
        when(client.reservationsParEvenement(1L)).thenThrow(mock(RetryableException.class));

        assertThrows(ServiceUnavailableException.class, () ->
                validator(true).remplacerReservation(evenement(1L, DEBUT), evenement(2L, DEBUT)));
        assertThrows(ServiceUnavailableException.class, () -> validator(true).annulerReservations(1L));
    }

    @Test
    @DisplayName("room.validation.enabled=false : aucun appel distant")
    void validationDesactivee_AucunAppel() {
        validator(false).remplacerReservation(evenement(1L, DEBUT), evenement(2L, DEBUT));

        verifyNoInteractions(client);
    }

    private RoomResourceServiceValidator validator(boolean actif) {
        return new RoomResourceServiceValidator(client, actif);
    }

    private static Evenement evenement(Long salleId, LocalDateTime debut) {
        return new Evenement(1L, "Hackathon", null, debut, debut.plusHours(2), salleId, 5L, 50,
                StatutEvenement.PUBLIE);
    }

    private static ReservationSalleResponse reservation(Long id, String statut) {
        ReservationSalleResponse reservation = new ReservationSalleResponse();
        reservation.setId(id);
        reservation.setStatut(statut);
        reservation.setEventId(1L);
        return reservation;
    }
}
