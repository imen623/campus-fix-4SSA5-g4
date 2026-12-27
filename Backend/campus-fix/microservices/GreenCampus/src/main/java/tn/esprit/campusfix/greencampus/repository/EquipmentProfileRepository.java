package tn.esprit.campusfix.greencampus.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;

public interface EquipmentProfileRepository extends MongoRepository<EquipmentProfile, String> {
}
