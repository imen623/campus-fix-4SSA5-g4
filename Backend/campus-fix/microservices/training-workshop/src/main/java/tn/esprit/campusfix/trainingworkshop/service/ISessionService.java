package tn.esprit.campusfix.trainingworkshop.service;

import java.util.List;
import tn.esprit.campusfix.trainingworkshop.dto.SessionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.SessionResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatsResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatutRequest;

public interface ISessionService {

    SessionResponse createSession(SessionRequest request);

    List<SessionResponse> getAllSessions();

    SessionResponse getSessionById(Long id);

    SessionResponse updateSession(Long id, SessionRequest request);

    void deleteSession(Long id);

    List<SessionResponse> getSessionsByFormation(Long formationId);

    SessionResponse updateStatut(Long id, SessionStatutRequest request);

    SessionStatsResponse getSessionStats(Long id);
}
