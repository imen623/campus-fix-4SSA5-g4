package tn.esprit.campusfix.event.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.event.entity.Club;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.repository.ClubRepository;
import tn.esprit.campusfix.event.repository.EvenementRepository;

import java.time.LocalDateTime;

/**
 * Initialiseur de données de test exécuté au démarrage uniquement sous le profil 'dev'.
 * Insère 3 clubs et 3 événements d'exemple si leurs tables respectives sont vides.
 */
@Component
@Profile("dev")
public class DevDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataLoader.class);

    private final EvenementRepository evenementRepository;
    private final ClubRepository clubRepository;

    public DevDataLoader(EvenementRepository evenementRepository, ClubRepository clubRepository) {
        this.evenementRepository = evenementRepository;
        this.clubRepository = clubRepository;
    }

    @Override
    public void run(String... args) {
        if (clubRepository.count() == 0) {
            log.info("Chargement des clubs de test pour le profil dev...");

            clubRepository.save(new Club(
                    "Club Robotique & IA",
                    "Club étudiant dédié à la robotique, à l'intelligence artificielle et aux hackathons."
            ));
            clubRepository.save(new Club(
                    "Club Cloud & Cybersécurité",
                    "Club axé sur le cloud computing, DevOps et la sécurité des systèmes."
            ));
            clubRepository.save(new Club(
                    "Club Développement Web & Mobile",
                    "Club d'entraide et de projets collaboratifs en génie logiciel."
            ));

            log.info("3 clubs de test insérés avec succès en base de données.");
        } else {
            log.info("La table club contient déjà des données, saut de l'initialisation des clubs.");
        }

        if (evenementRepository.count() == 0) {
            log.info("Chargement des données de test pour le profil dev...");

            LocalDateTime now = LocalDateTime.now();

            Evenement event1 = new Evenement(
                    null,
                    "Hackathon Campus-Fix 2026",
                    "Grand hackathon annuel de développement d'applications universitaires.",
                    now.plusDays(7).withHour(9).withMinute(0).withSecond(0),
                    now.plusDays(9).withHour(18).withMinute(0).withSecond(0),
                    1L,
                    101L,
                    10L,
                    50,
                    StatutEvenement.PUBLIE
            );

            Evenement event2 = new Evenement(
                    null,
                    "Atelier Spring Boot & Microservices",
                    "Atelier pratique d'initiation aux microservices avec Spring Boot et Spring Cloud.",
                    now.plusDays(14).withHour(14).withMinute(0).withSecond(0),
                    now.plusDays(14).withHour(17).withMinute(0).withSecond(0),
                    1L,
                    102L,
                    11L,
                    30,
                    StatutEvenement.BROUILLON
            );

            Evenement event3 = new Evenement(
                    null,
                    "Conférence Cybersécurité & Cloud",
                    "Conférence animée par des experts de l'industrie sur la sécurité des conteneurs.",
                    now.plusDays(21).withHour(10).withMinute(0).withSecond(0),
                    now.plusDays(21).withHour(12).withMinute(30).withSecond(0),
                    2L,
                    201L,
                    12L,
                    100,
                    StatutEvenement.PUBLIE
            );

            evenementRepository.save(event1);
            evenementRepository.save(event2);
            evenementRepository.save(event3);

            log.info("3 événements de test insérés avec succès en base de données.");
        } else {
            log.info("La base de données contient déjà des événements, saut de l'initialisation des données de test.");
        }
    }
}
