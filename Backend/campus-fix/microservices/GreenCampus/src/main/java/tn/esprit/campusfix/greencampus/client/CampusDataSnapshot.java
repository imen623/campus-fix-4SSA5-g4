package tn.esprit.campusfix.greencampus.client;

import java.util.List;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;

public record CampusDataSnapshot(List<RemoteEvent> events, List<RemoteReservation> reservations) {

    public CampusDataSnapshot {
        events = List.copyOf(events);
        reservations = List.copyOf(reservations);
    }
}
