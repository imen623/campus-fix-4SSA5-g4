package tn.esprit.campusfix.trainingworkshop.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.ModeSession;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;
import tn.esprit.campusfix.trainingworkshop.repository.FormationRepository;
import tn.esprit.campusfix.trainingworkshop.repository.InscriptionRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@Component
@Slf4j
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final FormationRepository formationRepository;
    private final SessionRepository sessionRepository;
    private final InscriptionRepository inscriptionRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (formationRepository.count() > 0 || sessionRepository.count() > 0 || inscriptionRepository.count() > 0) {
            log.debug("Donnees initiales deja presentes, initialisation ignoree");
            return;
        }

        Formation f1 = new Formation();
        f1.setTitre("Communication et Leadership");
        f1.setDescription("Atelier pratique sur la prise de parole en public et le travail en equipe.");
        f1.setCategorie(CategorieFormation.SOFT_SKILLS);
        f1.setNiveau(NiveauFormation.INTERMEDIAIRE);
        f1.setDureeHeures(12);
        f1.setStatut(StatutFormation.ACTIVE);

        Formation f2 = new Formation();
        f2.setTitre("Docker & Microservices Spring Boot");
        f2.setDescription("Conteneurisation d'applications Spring Boot et orchestration multi-services.");
        f2.setCategorie(CategorieFormation.OUTILS);
        f2.setNiveau(NiveauFormation.AVANCE);
        f2.setDureeHeures(16);
        f2.setStatut(StatutFormation.ACTIVE);

        Formation f3 = new Formation();
        f3.setTitre("Anglais Technique Professionnel");
        f3.setDescription("Preparation a la redaction technique et aux presentations professionnelles.");
        f3.setCategorie(CategorieFormation.LANGUES);
        f3.setNiveau(NiveauFormation.DEBUTANT);
        f3.setDureeHeures(20);
        f3.setStatut(StatutFormation.ACTIVE);

        formationRepository.saveAll(List.of(f1, f2, f3));

        LocalDate today = LocalDate.now();

        Session s1 = new Session();
        s1.setFormation(f1);
        s1.setDateDebut(today);
        s1.setDateFin(today.plusDays(2));
        s1.setHeureDebut(LocalTime.of(9, 0));
        s1.setHeureFin(LocalTime.of(13, 0));
        s1.setFormateurId(10L);
        s1.setFormateurNom("Amira Mansouri");
        s1.setSalleId(101L);
        s1.setEventId(null);
        s1.setMode(ModeSession.PRESENTIEL);
        s1.setCapaciteMax(15);
        s1.setNbInscrits(2);
        s1.setStatut(StatutSession.EN_COURS);

        Session s2 = new Session();
        s2.setFormation(f2);
        s2.setDateDebut(today.plusDays(5));
        s2.setDateFin(today.plusDays(7));
        s2.setHeureDebut(LocalTime.of(14, 0));
        s2.setHeureFin(LocalTime.of(17, 30));
        s2.setFormateurId(11L);
        s2.setFormateurNom("Karim Gharbi");
        s2.setSalleId(202L);
        s2.setEventId(1L);
        s2.setMode(ModeSession.PRESENTIEL);
        s2.setCapaciteMax(2);
        s2.setNbInscrits(1);
        s2.setStatut(StatutSession.OUVERTE);

        Session s3 = new Session();
        s3.setFormation(f2);
        s3.setDateDebut(today.plusDays(12));
        s3.setDateFin(today.plusDays(14));
        s3.setHeureDebut(LocalTime.of(18, 0));
        s3.setHeureFin(LocalTime.of(20, 0));
        s3.setFormateurId(11L);
        s3.setFormateurNom("Karim Gharbi");
        s3.setSalleId(203L);
        s3.setEventId(null);
        s3.setMode(ModeSession.EN_LIGNE);
        s3.setCapaciteMax(25);
        s3.setNbInscrits(0);
        s3.setStatut(StatutSession.PLANIFIEE);

        Session s4 = new Session();
        s4.setFormation(f3);
        s4.setDateDebut(today.plusDays(3));
        s4.setDateFin(today.plusDays(6));
        s4.setHeureDebut(LocalTime.of(10, 0));
        s4.setHeureFin(LocalTime.of(12, 0));
        s4.setFormateurId(12L);
        s4.setFormateurNom("Sonia Ben Salem");
        s4.setSalleId(105L);
        s4.setEventId(2L);
        s4.setMode(ModeSession.EN_LIGNE);
        s4.setCapaciteMax(20);
        s4.setNbInscrits(1);
        s4.setStatut(StatutSession.OUVERTE);

        sessionRepository.saveAll(List.of(s1, s2, s3, s4));

        Inscription i1 = new Inscription(null, s1, 1L, LocalDateTime.now().minusDays(3), StatutInscription.CONFIRMEE, List.of());
        Inscription i2 = new Inscription(null, s1, 2L, LocalDateTime.now().minusDays(2), StatutInscription.CONFIRMEE, List.of());
        Inscription i3 = new Inscription(null, s2, 1L, LocalDateTime.now().minusDays(1), StatutInscription.CONFIRMEE, List.of());
        Inscription i4 = new Inscription(null, s4, 3L, LocalDateTime.now().minusHours(5), StatutInscription.CONFIRMEE, List.of());

        inscriptionRepository.saveAll(List.of(i1, i2, i3, i4));
        log.info("Donnees initiales training-workshop inserees: 3 formations, 4 sessions, 4 inscriptions");
    }
}
