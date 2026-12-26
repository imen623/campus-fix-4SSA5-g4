package tn.esprit.campusfix.greencampus.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;

@FeignClient(name = "event", url = "${clients.event.url:}", configuration = CampusFeignConfiguration.class)
public interface EventClient {

    @GetMapping("/api/events")
    List<RemoteEvent> findAll();
}
