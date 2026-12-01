package tn.esprit.campusfix.user.strategy;

import java.util.Set;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;
import tn.esprit.campusfix.user.exception.ProfilInvalideException;

@Component
public class StandardProfilStrategy implements ProfilStrategy {

    @Override
    public Set<Role> supportedRoles() {
        return Set.of(
                Role.TECHNICIEN,
                Role.RESPONSABLE_MAINTENANCE,
                Role.RESPONSABLE_EVENEMENT,
                Role.GESTIONNAIRE_PARKING,
                Role.GESTIONNAIRE_OBJETS_TROUVES,
                Role.ADMIN);
    }

    @Override
    public void apply(Profil source, Profil target) {
        if (hasValue(source.getNumeroEtudiant()) || hasValue(source.getNiveau())) {
            throw new ProfilInvalideException(
                    "Les champs numeroEtudiant et niveau sont reserves au role ETUDIANT");
        }
        target.setNumeroEtudiant(null);
        target.setNiveau(null);
    }

    private boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }
}
