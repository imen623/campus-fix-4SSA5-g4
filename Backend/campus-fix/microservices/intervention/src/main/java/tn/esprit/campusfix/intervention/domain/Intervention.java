package tn.esprit.campusfix.intervention.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "interventions")
@Getter
@Setter
@NoArgsConstructor
public class Intervention {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false)
    private LocalDateTime datePlanifiee;

    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutIntervention statut = StatutIntervention.PLANIFIEE;

    @Column(nullable = false, length = 2000)
    private String description;

    // Identifiants externes : pas de relation JPA vers les autres microservices
    @Column(nullable = false)
    private Long signalementId;

    @Column(nullable = false)
    private Long equipementId;

    @Column(nullable = false)
    private Long demandeurId;

    // Une intervention planifiee peut attendre sa prise en charge par un technicien.
    @Column
    private Long technicienAffecteId;

    @Column(updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "createur_keycloak_id", length = 255, updatable = false)
    @Schema(description = "Identite Keycloak de l'auteur, enregistree a la creation",
            accessMode = Schema.AccessMode.READ_ONLY)
    private String createurKeycloakId;

    private LocalDateTime dateMiseAJour;

}
