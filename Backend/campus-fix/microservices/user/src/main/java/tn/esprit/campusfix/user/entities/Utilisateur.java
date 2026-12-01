package tn.esprit.campusfix.user.entities;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "utilisateurs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Utilisateur de Campus Fix")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    @Size(max = 255, message = "L'identifiant Keycloak ne doit pas depasser 255 caracteres")
    @Column(unique = true, length = 255)
    @Schema(description = "Identifiant externe Keycloak facultatif")
    private String keycloakId;

    @NotBlank(message = "Le nom d'utilisateur est obligatoire")
    @Size(max = 100, message = "Le nom d'utilisateur ne doit pas depasser 100 caracteres")
    @Column(nullable = false, unique = true, length = 100)
    @Schema(example = "ahmed.benali")
    private String username;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "L'email doit etre valide")
    @Size(max = 254, message = "L'email ne doit pas depasser 254 caracteres")
    @Column(nullable = false, unique = true, length = 254)
    @Schema(example = "ahmed.benali@esprit.tn")
    private String email;

    @NotBlank(message = "Le prenom est obligatoire")
    @Size(max = 100, message = "Le prenom ne doit pas depasser 100 caracteres")
    @Column(nullable = false, length = 100)
    @Schema(example = "Ahmed")
    private String prenom;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas depasser 100 caracteres")
    @Column(nullable = false, length = 100)
    @Schema(example = "Ben Ali")
    private String nom;

    @NotNull(message = "Le role est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Schema(example = "ETUDIANT")
    private Role role;

    @NotNull(message = "Le statut est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Schema(example = "ACTIF")
    private StatutUtilisateur statut;

    @Valid
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "profil_id", unique = true)
    @Schema(description = "Profil facultatif de l'utilisateur", nullable = true)
    private Profil profil;
}
