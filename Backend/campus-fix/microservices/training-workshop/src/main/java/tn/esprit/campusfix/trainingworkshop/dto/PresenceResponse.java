package tn.esprit.campusfix.trainingworkshop.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.Presence;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PresenceResponse {

    private Long id;
    private Long inscriptionId;
    private Long sessionId;
    private Long userId;
    private LocalDate dateSeance;
    private StatutPresence statut;
    private String remarque;

    public static PresenceResponse fromEntity(Presence presence) {
        return new PresenceResponse(
                presence.getId(),
                presence.getInscription().getId(),
                presence.getInscription().getSession().getId(),
                presence.getInscription().getUserId(),
                presence.getDateSeance(),
                presence.getStatut(),
                presence.getRemarque()
        );
    }
}
