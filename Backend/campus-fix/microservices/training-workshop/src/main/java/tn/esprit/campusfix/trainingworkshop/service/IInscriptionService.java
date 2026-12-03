package tn.esprit.campusfix.trainingworkshop.service;

import java.util.List;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionResponse;

public interface IInscriptionService {

    InscriptionResponse createInscription(InscriptionRequest request);

    InscriptionResponse getInscriptionById(Long id);

    void cancelInscription(Long id);

    List<InscriptionResponse> getInscriptionsBySession(Long sessionId);

    List<InscriptionResponse> getInscriptionsByUser(Long userId);
}
