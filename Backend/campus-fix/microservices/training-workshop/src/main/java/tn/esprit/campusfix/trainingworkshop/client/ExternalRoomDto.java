package tn.esprit.campusfix.trainingworkshop.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExternalRoomDto {
    private Long id;
    private String nom;
    private Integer capacite;
    private String localisation;
}
