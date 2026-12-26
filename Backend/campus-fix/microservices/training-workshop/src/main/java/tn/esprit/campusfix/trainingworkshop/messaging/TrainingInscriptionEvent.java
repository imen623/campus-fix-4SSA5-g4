package tn.esprit.campusfix.trainingworkshop.messaging;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class TrainingInscriptionEvent implements Serializable {

    private Long inscriptionId;
    private Long sessionId;
    private Long formationId;
    private String formationTitre;
    private Long userId;
    private StatutInscription statut;
    private String eventType;
    private LocalDateTime occurredAt;

    public static TrainingInscriptionEvent fromInscription(Inscription inscription, String eventType) {
        return new TrainingInscriptionEvent(
                inscription.getId(),
                inscription.getSession().getId(),
                inscription.getSession().getFormation().getId(),
                inscription.getSession().getFormation().getTitre(),
                inscription.getUserId(),
                inscription.getStatut(),
                eventType,
                LocalDateTime.now()
        );
    }
}
