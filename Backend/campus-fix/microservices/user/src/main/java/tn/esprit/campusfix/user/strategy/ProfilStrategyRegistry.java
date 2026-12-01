package tn.esprit.campusfix.user.strategy;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.user.entities.Role;

@Component
public class ProfilStrategyRegistry {

    private final Map<Role, ProfilStrategy> strategiesByRole = new EnumMap<>(Role.class);

    public ProfilStrategyRegistry(List<ProfilStrategy> strategies) {
        for (ProfilStrategy strategy : strategies) {
            Set<Role> supportedRoles = strategy.supportedRoles();
            if (supportedRoles == null || supportedRoles.isEmpty()) {
                throw new IllegalStateException("Une strategie de profil doit declarer au moins un role");
            }
            for (Role role : supportedRoles) {
                if (role == null) {
                    throw new IllegalStateException("Une strategie de profil declare un role null");
                }
                ProfilStrategy previous = strategiesByRole.putIfAbsent(role, strategy);
                if (previous != null) {
                    throw new IllegalStateException("Plusieurs strategies de profil sont declarees pour le role " + role);
                }
            }
        }

        Set<Role> missingRoles = EnumSet.allOf(Role.class);
        missingRoles.removeAll(strategiesByRole.keySet());
        if (!missingRoles.isEmpty()) {
            throw new IllegalStateException("Aucune strategie de profil declaree pour les roles " + missingRoles);
        }
    }

    public ProfilStrategy getStrategy(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Le role est obligatoire pour choisir une strategie de profil");
        }
        ProfilStrategy strategy = strategiesByRole.get(role);
        if (strategy == null) {
            throw new IllegalArgumentException("Aucune strategie de profil declaree pour le role " + role);
        }
        return strategy;
    }
}
