package tn.esprit.campusfix.lostfound.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.lostfound.client.IntegrationClientService;
import tn.esprit.campusfix.lostfound.entity.Reclamation;
import tn.esprit.campusfix.lostfound.exception.ResourceNotFoundException;
import tn.esprit.campusfix.lostfound.repository.DeclarationRepository;
import tn.esprit.campusfix.lostfound.repository.ReclamationRepository;

import java.util.Set;

/**
 * Regles de propriete : chacun gere ses propres declarations et reclamations,
 * GESTIONNAIRE_OBJETS_TROUVES et ADMIN peuvent tout traiter.
 */
@Service
@Transactional(readOnly = true)
public class AccesService {

    private static final String ADMIN = "ROLE_ADMIN";
    private static final String GESTIONNAIRE = "ROLE_GESTIONNAIRE_OBJETS_TROUVES";

    private final IntegrationClientService integrationClientService;
    private final DeclarationRepository declarationRepository;
    private final ReclamationRepository reclamationRepository;

    public AccesService(IntegrationClientService integrationClientService,
                        DeclarationRepository declarationRepository,
                        ReclamationRepository reclamationRepository) {
        this.integrationClientService = integrationClientService;
        this.declarationRepository = declarationRepository;
        this.reclamationRepository = reclamationRepository;
    }

    /**
     * Auteur d'une creation : l'utilisateur du JWT. Un autre userId n'est accepte que d'un ADMIN,
     * seul role de lost-found autorise par le service User a consulter n'importe quel compte.
     */
    public Long resoudreAuteur(Long userIdDemande) {
        if (userIdDemande != null && aUnRole(Set.of(ADMIN))) {
            integrationClientService.verifierUtilisateur(userIdDemande);
            return userIdDemande;
        }
        Long connecte = integrationClientService.getCurrentUser().getId();
        if (userIdDemande != null && !userIdDemande.equals(connecte)) {
            throw new AccessDeniedException("Vous ne pouvez pas agir au nom d'un autre utilisateur.");
        }
        return connecte;
    }

    public void verifierUtilisateur(Long userId) {
        exigerUnDe(userId);
    }

    public void verifierDeclaration(Long declarationId) {
        exigerUnDe(declarationRepository.findById(declarationId)
                .orElseThrow(() -> new ResourceNotFoundException("Déclaration non trouvée avec l'ID: " + declarationId))
                .getUserId());
    }

    /** Lecture d'une reclamation : son auteur ou l'auteur de la declaration. */
    public void verifierReclamation(Long reclamationId) {
        Reclamation reclamation = reclamationRepository.findById(reclamationId)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation non trouvée avec l'ID: " + reclamationId));
        exigerUnDe(reclamation.getUserId(), reclamation.getDeclaration().getUserId());
    }

    private void exigerUnDe(Long... autorises) {
        if (aUnRole(Set.of(ADMIN, GESTIONNAIRE))) {
            return;
        }
        Long connecte = integrationClientService.getCurrentUser().getId();
        for (Long autorise : autorises) {
            if (autorise != null && autorise.equals(connecte)) {
                return;
            }
        }
        throw new AccessDeniedException("Cette opération est réservée à l'auteur ou au gestionnaire des objets trouvés.");
    }

    private static boolean aUnRole(Set<String> roles) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> roles.contains(authority.getAuthority()));
    }
}
