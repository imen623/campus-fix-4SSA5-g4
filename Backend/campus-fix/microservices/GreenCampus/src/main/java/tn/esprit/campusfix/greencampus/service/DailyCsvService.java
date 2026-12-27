package tn.esprit.campusfix.greencampus.service;

import java.time.LocalDate;
import tn.esprit.campusfix.greencampus.domain.DailyReport;

public interface DailyCsvService {
    LocalDate resolveDate(LocalDate date);

    byte[] generate(LocalDate date);

    DailyReport importCsv(LocalDate date, byte[] content, String subject);
}
