package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "event", fallback = EventClientFallback.class)
public interface EventClient {

    @GetMapping("/api/events/{id}")
    ExternalEventDto getEventById(@PathVariable("id") Long id);
}
