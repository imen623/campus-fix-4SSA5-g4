package tn.esprit.campusfix.greencampus.service.impl;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;
import tn.esprit.campusfix.greencampus.repository.EcologicalAlertRepository;

/** MongoDB transactions require the replica-set connection configured by the application. */
@Service
public class DailyImportWriter {
    private final DailyReportRepository reports;
    private final EcologicalAlertRepository alerts;

    public DailyImportWriter(DailyReportRepository reports, EcologicalAlertRepository alerts) {
        this.reports = reports;
        this.alerts = alerts;
    }

    @Transactional
    public DailyReport insert(DailyReport report, List<EcologicalAlert> newAlerts) {
        DailyReport inserted = reports.insert(report);
        if (!newAlerts.isEmpty()) {
            alerts.insert(newAlerts);
        }
        return inserted;
    }
}
