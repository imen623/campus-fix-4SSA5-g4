package tn.esprit.campusfix.user.strategy;

import java.util.Set;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;

@Component
public class EtudiantProfilStrategy implements ProfilStrategy {

    @Override
    public Set<Role> supportedRoles() {
        return Set.of(Role.ETUDIANT);
    }

    @Override
    public void apply(Profil source, Profil target) {
        target.setNumeroEtudiant(source.getNumeroEtudiant());
        target.setNiveau(source.getNiveau());
    }
}
