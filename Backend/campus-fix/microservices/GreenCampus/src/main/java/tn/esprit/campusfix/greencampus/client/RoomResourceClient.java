package tn.esprit.campusfix.greencampus.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;

@FeignClient(name = "room-resource", url = "${clients.room-resource.url:}",
        configuration = CampusFeignConfiguration.class)
public interface RoomResourceClient {

    @GetMapping("/api/reservations")
    List<RemoteReservation> findByStatut(@RequestParam("statut") String statut);
}
