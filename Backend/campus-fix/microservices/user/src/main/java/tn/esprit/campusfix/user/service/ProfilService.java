package tn.esprit.campusfix.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;
import tn.esprit.campusfix.user.strategy.ProfilStrategy;
import tn.esprit.campusfix.user.strategy.ProfilStrategyRegistry;

@Service
@RequiredArgsConstructor
public class ProfilService {

    private final ProfilStrategyRegistry profilStrategyRegistry;

    public Profil updateProfil(Role role, Profil source, Profil existingProfil) {
        if (source == null) {
            return null;
        }

        Profil normalizedSource = new Profil();
        normalizedSource.setTelephone(trimToNull(source.getTelephone()));
        normalizedSource.setNumeroEtudiant(trimToNull(source.getNumeroEtudiant()));
        normalizedSource.setDepartement(trimToNull(source.getDepartement()));
        normalizedSource.setNiveau(trimToNull(source.getNiveau()));

        ProfilStrategy strategy = profilStrategyRegistry.getStrategy(role);
        Profil target = existingProfil == null ? new Profil() : existingProfil;
        strategy.apply(normalizedSource, target);
        target.setTelephone(normalizedSource.getTelephone());
        target.setDepartement(normalizedSource.getDepartement());
        return target;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
