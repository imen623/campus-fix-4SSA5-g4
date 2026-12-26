package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.stereotype.Component;

@Component
public class RoomClientFallback implements RoomClient {

    @Override
    public ExternalRoomDto getRoomById(Long id) {
        return new ExternalRoomDto(
                id,
                "Salle #" + id,
                30,
                "Bloc A - Esprit"
        );
    }
}
