package tn.esprit.campusfix.roomresource.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.roomresource.dto.ReservationRequestDTO;
import tn.esprit.campusfix.roomresource.dto.ReservationResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Reservation;
import tn.esprit.campusfix.roomresource.entity.Ressource;
import tn.esprit.campusfix.roomresource.enums.ReservationStatus;
import tn.esprit.campusfix.roomresource.enums.RessourceStatus;
import tn.esprit.campusfix.roomresource.enums.RessourceType;
import tn.esprit.campusfix.roomresource.exception.BusinessConflictException;
import tn.esprit.campusfix.roomresource.exception.InvalidPeriodException;
import tn.esprit.campusfix.roomresource.repository.ReservationRepository;
import tn.esprit.campusfix.roomresource.repository.RessourceRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RessourceRepository ressourceRepository;

    private ReservationServiceImpl service;

    private final LocalDateTime debut = LocalDateTime.of(2027, 6, 15, 9, 0);
    private final LocalDateTime fin = LocalDateTime.of(2027, 6, 15, 11, 0);

    @BeforeEach
    void setUp() {
        service = new ReservationServiceImpl(
                reservationRepository,
                ressourceRepository,
                new RessourceServiceImpl(ressourceRepository, reservationRepository)
        );
    }

    private Ressource activeRoom(Long id, String nom) {
        return Ressource.builder()
                .id(id)
                .nom(nom)
                .type(RessourceType.SALLE)
                .categorie("Cours")
                .localisation("Bloc A")
                .capacite(30)
                .statut(RessourceStatus.ACTIVE)
                .build();
    }

    @Test
    void createReservation_createsPendingReservationWithResources() {
        Ressource room = activeRoom(1L, "Amphi A");
        ReservationRequestDTO req = ReservationRequestDTO.builder()
                .dateDebut(debut)
                .dateFin(fin)
                .motif("Conference")
                .userId(10L)
                .eventId(42L)
                .ressourceIds(Set.of(1L))
                .build();

        when(ressourceRepository.findById(1L)).thenReturn(Optional.of(room));
        when(reservationRepository.findOverlappingConfirmedReservations(1L, debut, fin)).thenReturn(List.of());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(100L);
            return r;
        });

        ReservationResponseDTO res = service.createReservation(req);

        assertEquals(100L, res.getId());
        assertEquals(ReservationStatus.EN_ATTENTE, res.getStatut());
        assertEquals(42L, res.getEventId());
        assertEquals(1, res.getRessources().size());
    }

    @Test
    void createReservation_rejectsInvalidPeriod() {
        ReservationRequestDTO req = ReservationRequestDTO.builder()
                .dateDebut(fin)
                .dateFin(debut)
                .motif("Erreur")
                .userId(10L)
                .ressourceIds(Set.of(1L))
                .build();

        assertThrows(InvalidPeriodException.class, () -> service.createReservation(req));
    }

    @Test
    void createReservation_rejectsMaintenanceResource() {
        Ressource maintenanceRoom = activeRoom(2L, "Lab 204");
        maintenanceRoom.setStatut(RessourceStatus.EN_MAINTENANCE);

        ReservationRequestDTO req = ReservationRequestDTO.builder()
                .dateDebut(debut)
                .dateFin(fin)
                .motif("TP")
                .userId(10L)
                .ressourceIds(Set.of(2L))
                .build();

        when(ressourceRepository.findById(2L)).thenReturn(Optional.of(maintenanceRoom));

        assertThrows(BusinessConflictException.class, () -> service.createReservation(req));
    }

    @Test
    void createReservation_rejectsOverlappingConfirmedReservation() {
        Ressource room = activeRoom(1L, "Amphi A");
        Reservation existing = Reservation.builder().id(50L).statut(ReservationStatus.CONFIRMEE).build();

        ReservationRequestDTO req = ReservationRequestDTO.builder()
                .dateDebut(debut)
                .dateFin(fin)
                .motif("Conflit")
                .userId(11L)
                .ressourceIds(Set.of(1L))
                .build();

        when(ressourceRepository.findById(1L)).thenReturn(Optional.of(room));
        when(reservationRepository.findOverlappingConfirmedReservations(1L, debut, fin)).thenReturn(List.of(existing));

        assertThrows(BusinessConflictException.class, () -> service.createReservation(req));
    }

    @Test
    void updateReservationStatus_confirmThrowsWhenConflictAppears() {
        Ressource room = activeRoom(1L, "Amphi A");
        Reservation pending = Reservation.builder()
                .id(10L)
                .dateDebut(debut)
                .dateFin(fin)
                .motif("Demo")
                .statut(ReservationStatus.EN_ATTENTE)
                .userId(5L)
                .build();
        pending.addRessource(room);

        Reservation otherConfirmed = Reservation.builder().id(11L).statut(ReservationStatus.CONFIRMEE).build();

        when(reservationRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(reservationRepository.findOverlappingConfirmedReservationsExcludingId(1L, 10L, debut, fin))
                .thenReturn(List.of(otherConfirmed));

        assertThrows(BusinessConflictException.class,
                () -> service.updateReservationStatus(10L, ReservationStatus.CONFIRMEE));
    }

    @Test
    void cancelReservation_setsStatusToAnnulee() {
        Reservation r = Reservation.builder()
                .id(20L)
                .dateDebut(debut)
                .dateFin(fin)
                .motif("Annulable")
                .statut(ReservationStatus.CONFIRMEE)
                .userId(5L)
                .build();

        when(reservationRepository.findById(20L)).thenReturn(Optional.of(r));

        service.cancelReservation(20L);

        assertEquals(ReservationStatus.ANNULEE, r.getStatut());
        verify(reservationRepository).save(r);
    }

    @Test
    void checkAvailability_returnsFalseWhenInactive() {
        Ressource inactive = activeRoom(3L, "Vieille salle");
        inactive.setStatut(RessourceStatus.INACTIVE);

        when(ressourceRepository.findById(3L)).thenReturn(Optional.of(inactive));

        assertFalse(service.checkAvailability(3L, debut, fin));
    }
}
