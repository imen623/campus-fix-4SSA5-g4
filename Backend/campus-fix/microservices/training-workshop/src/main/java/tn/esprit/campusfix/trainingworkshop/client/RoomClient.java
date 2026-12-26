package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "room-resource", fallback = RoomClientFallback.class)
public interface RoomClient {

    @GetMapping("/api/rooms/{id}")
    ExternalRoomDto getRoomById(@PathVariable("id") Long id);
}
