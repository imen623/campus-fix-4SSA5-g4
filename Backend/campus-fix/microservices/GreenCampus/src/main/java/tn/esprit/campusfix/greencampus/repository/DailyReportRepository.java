package tn.esprit.campusfix.greencampus.repository;

import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import tn.esprit.campusfix.greencampus.domain.DailyReport;

public interface DailyReportRepository extends MongoRepository<DailyReport, String> {
    @Query("{'date': {'$gte': ?0, '$lte': ?1}}")
    Page<DailyReport> findByDateBetween(LocalDate dateDebut, LocalDate dateFin, Pageable pageable);

    Page<DailyReport> findByDateGreaterThanEqual(LocalDate dateDebut, Pageable pageable);

    Page<DailyReport> findByDateLessThanEqual(LocalDate dateFin, Pageable pageable);
}
