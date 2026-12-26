package tn.esprit.campusfix.lostfound.messaging;

import lombok.*;
import tn.esprit.campusfix.lostfound.entity.Declaration;
import tn.esprit.campusfix.lostfound.entity.Reclamation;
import tn.esprit.campusfix.lostfound.entity.StatutDeclaration;
import tn.esprit.campusfix.lostfound.entity.TypeDeclaration;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class LostFoundEvent implements Serializable {

    private String eventType;
    private Long declarationId;
    private String declarationTitre;
    private TypeDeclaration typeDeclaration;
    private StatutDeclaration statutDeclaration;
    private Long declarantId;
    /** Absents si l'evenement ne concerne aucune reclamation. */
    private Long reclamationId;
    private Long reclamantId;
    private LocalDateTime occurredAt;

    public static LostFoundEvent of(String eventType, Declaration declaration, Reclamation reclamation) {
        return LostFoundEvent.builder()
                .eventType(eventType)
                .declarationId(declaration.getId())
                .declarationTitre(declaration.getTitre())
                .typeDeclaration(declaration.getTypeDeclaration())
                .statutDeclaration(declaration.getStatut())
                .declarantId(declaration.getUserId())
                .reclamationId(reclamation != null ? reclamation.getId() : null)
                .reclamantId(reclamation != null ? reclamation.getUserId() : null)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}
