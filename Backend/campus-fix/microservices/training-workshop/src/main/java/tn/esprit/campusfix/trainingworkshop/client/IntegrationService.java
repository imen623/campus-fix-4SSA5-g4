package tn.esprit.campusfix.trainingworkshop.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class IntegrationService {

    private final UserClient userClient;
    private final RoomClient roomClient;
    private final EventClient eventClient;
    private final UserClientFallback userClientFallback;
    private final RoomClientFallback roomClientFallback;
    private final EventClientFallback eventClientFallback;

    @Value("${integration.mock-enabled:true}")
    private boolean mockEnabled;

    public ExternalUserDto getUser(Long userId) {
        if (mockEnabled) {
            return userClientFallback.getUserById(userId);
        }
        try {
            return userClient.getUserById(userId);
        } catch (Exception ex) {
            log.warn("Service user indisponible pour id={}, utilisation du fallback: {}", userId, ex.getMessage());
            return userClientFallback.getUserById(userId);
        }
    }

    public ExternalRoomDto getRoom(Long roomId) {
        if (mockEnabled) {
            return roomClientFallback.getRoomById(roomId);
        }
        try {
            return roomClient.getRoomById(roomId);
        } catch (Exception ex) {
            log.warn("Service room-resource indisponible pour id={}, utilisation du fallback: {}", roomId, ex.getMessage());
            return roomClientFallback.getRoomById(roomId);
        }
    }

    public ExternalEventDto getEvent(Long eventId) {
        if (eventId == null) {
            return null;
        }
        if (mockEnabled) {
            return eventClientFallback.getEventById(eventId);
        }
        try {
            return eventClient.getEventById(eventId);
        } catch (Exception ex) {
            log.warn("Service event indisponible pour id={}, utilisation du fallback: {}", eventId, ex.getMessage());
            return eventClientFallback.getEventById(eventId);
        }
    }
}
