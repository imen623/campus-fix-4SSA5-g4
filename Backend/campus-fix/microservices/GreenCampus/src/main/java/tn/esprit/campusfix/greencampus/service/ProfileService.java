package tn.esprit.campusfix.greencampus.service;

import java.util.List;
import tn.esprit.campusfix.greencampus.dto.request.EquipmentProfileRequest;
import tn.esprit.campusfix.greencampus.dto.response.EquipmentProfileResponse;

public interface ProfileService {
    List<EquipmentProfileResponse> list();
    EquipmentProfileResponse get(String categorie);
    EquipmentProfileResponse create(EquipmentProfileRequest request);
    EquipmentProfileResponse update(String categorie, EquipmentProfileRequest request);
    void delete(String categorie);
}
