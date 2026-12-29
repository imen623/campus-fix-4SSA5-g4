package tn.esprit.campusfix.roomresource.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.campusfix.roomresource.entity.Reservation;
import tn.esprit.campusfix.roomresource.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByRessourcesId(Long ressourceId);

    List<Reservation> findByUserId(Long userId);

    List<Reservation> findByCreatedBy(String createdBy);

    List<Reservation> findByEventId(Long eventId);

    List<Reservation> findByStatut(ReservationStatus statut);

    @Query("""
        SELECT r FROM Reservation r 
        JOIN r.ressources res 
        WHERE res.id = :ressourceId 
        AND r.statut = tn.esprit.campusfix.roomresource.enums.ReservationStatus.CONFIRMEE 
        AND r.dateDebut < :fin 
        AND r.dateFin > :debut
    """)
    List<Reservation> findOverlappingConfirmedReservations(
        @Param("ressourceId") Long ressourceId,
        @Param("debut") LocalDateTime debut,
        @Param("fin") LocalDateTime fin
    );

    @Query("""
        SELECT r FROM Reservation r 
        JOIN r.ressources res 
        WHERE res.id = :ressourceId 
        AND r.id <> :reservationId 
        AND r.statut = tn.esprit.campusfix.roomresource.enums.ReservationStatus.CONFIRMEE 
        AND r.dateDebut < :fin 
        AND r.dateFin > :debut
    """)
    List<Reservation> findOverlappingConfirmedReservationsExcludingId(
        @Param("ressourceId") Long ressourceId,
        @Param("reservationId") Long reservationId,
        @Param("debut") LocalDateTime debut,
        @Param("fin") LocalDateTime fin
    );
}
