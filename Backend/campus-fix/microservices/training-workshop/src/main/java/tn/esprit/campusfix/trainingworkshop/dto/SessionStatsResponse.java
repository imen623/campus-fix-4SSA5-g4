package tn.esprit.campusfix.trainingworkshop.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessionStatsResponse {

    private Long sessionId;
    private Integer capaciteMax;
    private Integer nbInscrits;
    private long nbListeAttente;
    private double tauxRemplissage;
    private long totalPresences;
    private long nbPresents;
    private long nbRetards;
    private long nbAbsents;
    private long nbExcuses;
    private double tauxPresence;
}
