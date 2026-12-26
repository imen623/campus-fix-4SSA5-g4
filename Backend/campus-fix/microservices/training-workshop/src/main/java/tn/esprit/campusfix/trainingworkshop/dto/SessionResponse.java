package tn.esprit.campusfix.trainingworkshop.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.ModeSession;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessionResponse {

    private Long id;
    private Long formationId;
    private String formationTitre;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private LocalTime heureDebut;
    private LocalTime heureFin;
    private Long formateurId;
    private String formateurNom;
    private Long salleId;
    private Long eventId;
    private ModeSession mode;
    private Integer capaciteMax;
    private Integer nbInscrits;
    private StatutSession statut;

    public static SessionResponse fromEntity(Session session) {
        return new SessionResponse(
                session.getId(),
                session.getFormation().getId(),
                session.getFormation().getTitre(),
                session.getDateDebut(),
                session.getDateFin(),
                session.getHeureDebut(),
                session.getHeureFin(),
                session.getFormateurId(),
                session.getFormateurNom(),
                session.getSalleId(),
                session.getEventId(),
                session.getMode(),
                session.getCapaciteMax(),
                session.getNbInscrits(),
                session.getStatut()
        );
    }
}
