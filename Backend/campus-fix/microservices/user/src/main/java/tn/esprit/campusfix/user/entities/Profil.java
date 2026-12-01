package tn.esprit.campusfix.user.entities;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "profils")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Profil facultatif avec des regles propres au role de l'utilisateur")
public class Profil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    @Size(max = 30, message = "Le telephone ne doit pas depasser 30 caracteres")
    @Column(length = 30)
    @Schema(description = "Facultatif, commun a tous les roles", example = "+216 12345678")
    private String telephone;

    @Size(max = 100, message = "Le numero etudiant ne doit pas depasser 100 caracteres")
    @Column(length = 100)
    @Schema(description = "Facultatif, reserve au role ETUDIANT", example = "ETU2026001")
    private String numeroEtudiant;

    @Size(max = 100, message = "Le departement ne doit pas depasser 100 caracteres")
    @Column(length = 100)
    @Schema(description = "Facultatif, commun a tous les roles", example = "Informatique")
    private String departement;

    @Size(max = 50, message = "Le niveau ne doit pas depasser 50 caracteres")
    @Column(length = 50)
    @Schema(description = "Facultatif, reserve au role ETUDIANT", example = "4eme année")
    private String niveau;
}
