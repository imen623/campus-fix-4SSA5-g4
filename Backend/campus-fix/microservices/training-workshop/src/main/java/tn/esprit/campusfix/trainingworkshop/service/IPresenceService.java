package tn.esprit.campusfix.trainingworkshop.service;

import java.util.List;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceRequest;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceResponse;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceUpdateRequest;

public interface IPresenceService {

    PresenceResponse createPresence(PresenceRequest request);

    PresenceResponse getPresenceById(Long id);

    PresenceResponse updatePresence(Long id, PresenceUpdateRequest request);

    void deletePresence(Long id);

    List<PresenceResponse> getPresencesBySession(Long sessionId);

    List<PresenceResponse> getPresencesByInscription(Long inscriptionId);
}
