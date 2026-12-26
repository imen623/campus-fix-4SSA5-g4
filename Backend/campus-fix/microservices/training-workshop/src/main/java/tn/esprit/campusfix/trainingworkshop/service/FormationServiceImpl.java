package tn.esprit.campusfix.trainingworkshop.service;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.trainingworkshop.dto.FormationRequest;
import tn.esprit.campusfix.trainingworkshop.dto.FormationResponse;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.repository.FormationRepository;
import tn.esprit.campusfix.trainingworkshop.repository.SessionRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FormationServiceImpl implements IFormationService {

    private final FormationRepository formationRepository;
    private final SessionRepository sessionRepository;

    @Override
    @Transactional
    public FormationResponse createFormation(FormationRequest request) {
        log.debug("Creation d'une formation: {}", request.getTitre());
        Formation formation = new Formation();
        applyRequest(request, formation, StatutFormation.ACTIVE);
        return FormationResponse.fromEntity(formationRepository.save(formation));
    }

    @Override
    public Page<FormationResponse> getFormations(
            CategorieFormation categorie,
            NiveauFormation niveau,
            StatutFormation statut,
            Pageable pageable) {
        Specification<Formation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categorie != null) {
                predicates.add(cb.equal(root.get("categorie"), categorie));
            }
            if (niveau != null) {
                predicates.add(cb.equal(root.get("niveau"), niveau));
            }
            if (statut != null) {
                predicates.add(cb.equal(root.get("statut"), statut));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return formationRepository.findAll(spec, pageable).map(FormationResponse::fromEntity);
    }

    @Override
    public FormationResponse getFormationById(Long id) {
        return FormationResponse.fromEntity(findFormationOrThrow(id));
    }

    @Override
    @Transactional
    public FormationResponse updateFormation(Long id, FormationRequest request) {
        log.debug("Modification de la formation id={}", id);
        Formation formation = findFormationOrThrow(id);
        applyRequest(request, formation, formation.getStatut());
        return FormationResponse.fromEntity(formationRepository.save(formation));
    }

    @Override
    @Transactional
    public void deleteFormation(Long id) {
        log.debug("Suppression de la formation id={}", id);
        Formation formation = findFormationOrThrow(id);
        if (sessionRepository.existsByFormationId(id)) {
            throw new ConflictException(
                    "Impossible de supprimer la formation " + id
                            + " car elle possede des sessions existantes; veuillez l'archiver (statut ARCHIVEE)");
        }
        formationRepository.delete(formation);
    }

    private Formation findFormationOrThrow(Long id) {
        return formationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formation introuvable avec l'identifiant " + id));
    }

    private void applyRequest(FormationRequest request, Formation formation, StatutFormation defaultStatut) {
        formation.setTitre(request.getTitre().trim());
        formation.setDescription(trimToNull(request.getDescription()));
        formation.setCategorie(request.getCategorie());
        formation.setNiveau(request.getNiveau());
        formation.setDureeHeures(request.getDureeHeures());
        formation.setStatut(request.getStatut() != null ? request.getStatut() : defaultStatut);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
