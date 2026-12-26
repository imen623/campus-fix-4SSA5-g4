package tn.esprit.campusfix.maintenance.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.campusfix.maintenance.enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identifiant unique du ticket", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long idTicket;

    @Schema(description = "Titre court du problème", example = "Fuite d'eau dans les toilettes")
    private String titre;

    @Schema(description = "Description détaillée du problème", example = "Il y a une fuite importante sous le lavabo du 2ème étage.")
    private String description;

    @Schema(description = "Date à laquelle le problème a été signalé", example = "2026-12-08T10:00:00")
    private LocalDateTime dateCreation;

    @Schema(description = "Date de création automatique de l'enregistrement", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @Schema(description = "Date de dernière modification automatique", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime updatedAt;

    // ==========================================
    // ENUMS AVEC LISTES DÉROULANTES DANS SWAGGER
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Schema(description = "Statut actuel du ticket",
            example = "OUVERT",
            allowableValues = {"OUVERT", "AFFECTE", "EN_COURS", "RESOLU", "CLOTURE", "ANNULE"})
    private StatutTicket statut;

    @Enumerated(EnumType.STRING)
    @Schema(description = "Niveau d'urgence du problème",
            example = "MOYENNE",
            allowableValues = {"FAIBLE", "MOYENNE", "ELEVEE", "URGENTE"})
    private Priorite priorite;

    @Enumerated(EnumType.STRING)
    @Schema(description = "Catégorie technique du problème",
            example = "PLOMBERIE",
            allowableValues = {"RESEAU", "EQUIPEMENT", "ELECTRICITE", "PLOMBERIE"})
    private Categorie categorie;

    // ==========================================
    // RÉFÉRENCES VERS LES AUTRES MICROSERVICES
    // ==========================================

    @Schema(description = "ID de l'utilisateur qui a créé le ticket", example = "1")
    private Long idUserCreateur;

    @Schema(description = "ID du technicien assigné au ticket", example = "5")
    private Long idTechnicienAssigne;

    @Schema(description = "ID de la ressource concernée (salle, équipement...)", example = "54")
    private Long idRessourceConcernee;

    // ==========================================
    // RELATION AVEC LES COMMENTAIRES
    // ==========================================

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    private List<TicketCommentaire> commentaires;

    // ==========================================
    // MÉTHODES DE CYCLE DE VIE (Audit)
    // ==========================================

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (dateCreation == null) dateCreation = LocalDateTime.now();
        if (statut == null) statut = StatutTicket.OUVERT;
        if (priorite == null) priorite = Priorite.MOYENNE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}