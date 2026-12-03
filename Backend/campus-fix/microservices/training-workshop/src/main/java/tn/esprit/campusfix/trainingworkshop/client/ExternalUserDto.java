package tn.esprit.campusfix.trainingworkshop.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExternalUserDto {
    private Long id;
    private String username;
    private String prenom;
    private String nom;
    private String email;
    private String role;
}
