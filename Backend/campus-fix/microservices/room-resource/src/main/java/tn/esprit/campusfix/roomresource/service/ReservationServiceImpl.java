package tn.esprit.campusfix.roomresource.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.roomresource.dto.ReservationRequestDTO;
import tn.esprit.campusfix.roomresource.dto.ReservationResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Reservation;
import tn.esprit.campusfix.roomresource.entity.Ressource;
import tn.esprit.campusfix.roomresource.enums.ReservationStatus;
import tn.esprit.campusfix.roomresource.enums.RessourceStatus;
import tn.esprit.campusfix.roomresource.exception.BusinessConflictException;
import tn.esprit.campusfix.roomresource.mapper.ReservationMapper;
import tn.esprit.campusfix.roomresource.exception.InvalidPeriodException;
import tn.esprit.campusfix.roomresource.exception.ResourceNotFoundException;
import tn.esprit.campusfix.roomresource.repository.ReservationRepository;
import tn.esprit.campusfix.roomresource.repository.RessourceRepository;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final RessourceRepository ressourceRepository;

    @Override
    public ReservationResponseDTO createReservation(ReservationRequestDTO dto) {
        if (!dto.getDateDebut().isBefore(dto.getDateFin())) {
            throw new InvalidPeriodException("La date de debut doit etre strictement anterieure a la date de fin");
        }

        if (dto.getRessourceIds() == null || dto.getRessourceIds().isEmpty()) {
            throw new BusinessConflictException("Une reservation doit concerner au moins une ressource");
        }

        Set<Ressource> ressourcesToReserve = new HashSet<>();

        for (Long ressourceId : dto.getRessourceIds()) {
            Ressource ressource = ressourceRepository.findById(ressourceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable avec l'identifiant : " + ressourceId));

            if (ressource.getStatut() != RessourceStatus.ACTIVE) {
                throw new BusinessConflictException("La ressource '" + ressource.getNom() + "' a le statut " + ressource.getStatut() + " et ne peut pas etre reservee");
            }

            List<Reservation> conflicts = reservationRepository.findOverlappingConfirmedReservations(
                    ressourceId,
                    dto.getDateDebut(),
                    dto.getDateFin()
            );

            if (!conflicts.isEmpty()) {
                throw new BusinessConflictException("Conflit detecte : La ressource '" + ressource.getNom() + "' fait deja l'objet d'une reservation confirmee sur ce creneau");
            }

            ressourcesToReserve.add(ressource);
        }

        Reservation reservation = Reservation.builder()
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .motif(dto.getMotif())
                .statut(ReservationStatus.EN_ATTENTE)
                .userId(dto.getUserId() != null ? dto.getUserId() : 0L)
                .eventId(dto.getEventId())
                .createdBy(ReservationAccess.currentSubject())
                .build();

        for (Ressource ressource : ressourcesToReserve) {
            reservation.addRessource(ressource);
        }

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    @Override
    public ReservationResponseDTO updateReservation(Long id, ReservationRequestDTO dto) {
        Reservation reservation = findEntityById(id);
        ReservationAccess.checkOwnerOrManager(reservation);

        if (reservation.getStatut() != ReservationStatus.EN_ATTENTE) {
            throw new BusinessConflictException("Seule une reservation en attente peut etre modifiee");
        }
        if (!dto.getDateDebut().isBefore(dto.getDateFin())) {
            throw new InvalidPeriodException("La date de debut doit etre strictement anterieure a la date de fin");
        }

        Set<Ressource> ressources = new HashSet<>();
        for (Long ressourceId : dto.getRessourceIds()) {
            Ressource ressource = ressourceRepository.findById(ressourceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable avec l'identifiant : " + ressourceId));
            if (ressource.getStatut() != RessourceStatus.ACTIVE) {
                throw new BusinessConflictException("La ressource '" + ressource.getNom() + "' n'est pas active");
            }
            if (!reservationRepository.findOverlappingConfirmedReservationsExcludingId(
                    ressourceId, id, dto.getDateDebut(), dto.getDateFin()).isEmpty()) {
                throw new BusinessConflictException("Conflit detecte : la ressource '" + ressource.getNom() + "' est deja reservee sur ce creneau");
            }
            ressources.add(ressource);
        }

        reservation.setDateDebut(dto.getDateDebut());
        reservation.setDateFin(dto.getDateFin());
        reservation.setMotif(dto.getMotif());
        reservation.setEventId(dto.getEventId());
        new HashSet<>(reservation.getRessources()).forEach(reservation::removeRessource);
        ressources.forEach(reservation::addRessource);

        return toResponse(reservationRepository.save(reservation));
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponseDTO getReservationById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDTO> getAllReservations() {
        return reservationRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDTO> getReservationsByUserId(Long userId) {
        return reservationRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDTO> getReservationsByEventId(Long eventId) {
        return reservationRepository.findByEventId(eventId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDTO> getReservationsByStatut(ReservationStatus statut) {
        return reservationRepository.findByStatut(statut)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ReservationResponseDTO updateReservationStatus(Long id, ReservationStatus newStatut) {
        Reservation reservation = findEntityById(id);

        if (newStatut == ReservationStatus.CONFIRMEE) {
            for (Ressource ressource : reservation.getRessources()) {
                if (ressource.getStatut() != RessourceStatus.ACTIVE) {
                    throw new BusinessConflictException("Impossible de confirmer : la ressource '" + ressource.getNom() + "' n'est plus active");
                }

                List<Reservation> conflicts = reservationRepository.findOverlappingConfirmedReservationsExcludingId(
                        ressource.getId(),
                        reservation.getId(),
                        reservation.getDateDebut(),
                        reservation.getDateFin()
                );

                if (!conflicts.isEmpty()) {
                    throw new BusinessConflictException("Impossible de confirmer : conflit de creneau detecte pour la ressource '" + ressource.getNom() + "'");
                }
            }
        }

        reservation.setStatut(newStatut);
        Reservation updated = reservationRepository.save(reservation);
        return toResponse(updated);
    }

    @Override
    public void cancelReservation(Long id) {
        Reservation reservation = findEntityById(id);
        ReservationAccess.checkOwnerOrManager(reservation);
        reservation.setStatut(ReservationStatus.ANNULEE);
        reservationRepository.save(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean checkAvailability(Long ressourceId, LocalDateTime debut, LocalDateTime fin) {
        if (!debut.isBefore(fin)) {
            throw new InvalidPeriodException("La date de debut doit etre anterieure a la date de fin");
        }

        Ressource ressource = ressourceRepository.findById(ressourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable : " + ressourceId));

        if (ressource.getStatut() != RessourceStatus.ACTIVE) {
            return false;
        }

        List<Reservation> conflicts = reservationRepository.findOverlappingConfirmedReservations(ressourceId, debut, fin);
        return conflicts.isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDTO> getMyReservations() {
        String subject = ReservationAccess.currentSubject();
        if (subject == null) {
            return List.of();
        }
        return reservationRepository.findByCreatedBy(subject).stream().map(this::toResponse).toList();
    }

    private ReservationResponseDTO toResponse(Reservation entity) {
        return ReservationMapper.toResponse(entity, ReservationAccess.currentSubject());
    }

    private Reservation findEntityById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation introuvable avec l'identifiant : " + id));
    }
}
