package tn.esprit.campusfix.lostfound.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.campusfix.lostfound.client.dto.RoomDTO;

// Resolu par Eureka ; integration.room-service.url ne sert qu'a forcer une adresse directe.
@FeignClient(name = "room-resource", url = "${integration.room-service.url:}", configuration = CampusFeignConfiguration.class)
public interface RoomClient {

    @GetMapping("/api/rooms/{id}")
    RoomDTO getRoomById(@PathVariable("id") Long id);
}
