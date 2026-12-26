package tn.esprit.campusfix.trainingworkshop.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExternalEventDto {
    private Long id;
    private String titre;
    private String statut;
}
