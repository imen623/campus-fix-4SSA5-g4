package tn.esprit.campusfix.trainingworkshop.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InscriptionResponse {

    private Long id;
    private Long sessionId;
    private Long userId;
    private LocalDateTime dateInscription;
    private StatutInscription statut;

    public static InscriptionResponse fromEntity(Inscription inscription) {
        return new InscriptionResponse(
                inscription.getId(),
                inscription.getSession().getId(),
                inscription.getUserId(),
                inscription.getDateInscription(),
                inscription.getStatut()
        );
    }
}
