package tn.esprit.campusfix.lostfound.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.campusfix.lostfound.client.dto.EventDTO;

// Resolu par Eureka ; integration.event-service.url ne sert qu'a forcer une adresse directe.
@FeignClient(name = "event", url = "${integration.event-service.url:}", configuration = CampusFeignConfiguration.class)
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventDTO getEventById(@PathVariable("id") Long id);
}
