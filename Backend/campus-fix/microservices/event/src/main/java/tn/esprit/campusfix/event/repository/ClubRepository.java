package tn.esprit.campusfix.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusfix.event.entity.Club;

public interface ClubRepository extends JpaRepository<Club, Long> {
}
