package tn.esprit.campusfix.roomresource.mapper;

import tn.esprit.campusfix.roomresource.dto.ReservationResponseDTO;
import tn.esprit.campusfix.roomresource.entity.Reservation;

import java.util.stream.Collectors;

public final class ReservationMapper {

    private ReservationMapper() {
    }

    public static ReservationResponseDTO toResponse(Reservation entity, String currentSubject) {
        return ReservationResponseDTO.builder()
                .id(entity.getId())
                .dateDebut(entity.getDateDebut())
                .dateFin(entity.getDateFin())
                .motif(entity.getMotif())
                .statut(entity.getStatut())
                .dateCreation(entity.getDateCreation())
                .userId(entity.getUserId())
                .mine(currentSubject != null && currentSubject.equals(entity.getCreatedBy()))
                .eventId(entity.getEventId())
                .ressources(entity.getRessources().stream()
                        .map(RessourceMapper::toResponse)
                        .collect(Collectors.toSet()))
                .build();
    }
}
