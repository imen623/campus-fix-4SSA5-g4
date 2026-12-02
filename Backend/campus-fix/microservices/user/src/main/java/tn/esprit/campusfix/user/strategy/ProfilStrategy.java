package tn.esprit.campusfix.user.strategy;

import java.util.Set;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;

public interface ProfilStrategy {

    Set<Role> supportedRoles();

    // Applique les regles du role aux champs specifiques, apres normalisation.
    void apply(Profil source, Profil target);
}
