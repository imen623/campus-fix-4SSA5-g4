package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.stereotype.Component;

@Component
public class EventClientFallback implements EventClient {

    @Override
    public ExternalEventDto getEventById(Long id) {
        return new ExternalEventDto(
                id,
                "Evenement #" + id,
                "PLANIFIE"
        );
    }
}
