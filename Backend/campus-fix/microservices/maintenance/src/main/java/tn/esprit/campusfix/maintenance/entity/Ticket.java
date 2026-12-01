package tn.esprit.campusfix.maintenance.entity;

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
    private Long idTicket;

    private String titre;
    private String description;
    private LocalDateTime dateCreation;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Enumerated(EnumType.STRING)
    private StatutTicket statut;

    @Enumerated(EnumType.STRING)
    private Priorite priorite;

    @Enumerated(EnumType.STRING)
    private Categorie categorie;

    // Références vers les autres microservices (simples IDs, pas de clé étrangère)
    private Long idUserCreateur;
    private Long idTechnicienAssigne;
    private Long idRessourceConcernee;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    private List<TicketCommentaire> commentaires;

    // Initialisation automatique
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