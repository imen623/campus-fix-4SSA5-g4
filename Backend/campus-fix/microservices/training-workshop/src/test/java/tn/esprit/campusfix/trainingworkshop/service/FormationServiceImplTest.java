package tn.esprit.campusfix.trainingworkshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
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

@ExtendWith(MockitoExtension.class)
class FormationServiceImplTest {

    @Mock
    private FormationRepository formationRepository;

    @Mock
    private SessionRepository sessionRepository;

    @InjectMocks
    private FormationServiceImpl formationService;

    @Test
    void createFormation_setsDefaultActiveStatusAndTrimsFields() {
        FormationRequest request = new FormationRequest(
                "  Docker Avance  ",
                "   ",
                CategorieFormation.OUTILS,
                NiveauFormation.AVANCE,
                16,
                null
        );
        when(formationRepository.save(any(Formation.class))).thenAnswer(inv -> {
            Formation f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FormationResponse response = formationService.createFormation(request);

        assertEquals(1L, response.getId());
        assertEquals("Docker Avance", response.getTitre());
        assertNull(response.getDescription());
        assertEquals(StatutFormation.ACTIVE, response.getStatut());
    }

    @Test
    void getFormations_returnsPagedResponses() {
        Formation formation = new Formation();
        formation.setId(1L);
        formation.setTitre("Leadership");
        formation.setCategorie(CategorieFormation.SOFT_SKILLS);
        formation.setNiveau(NiveauFormation.INTERMEDIAIRE);
        formation.setDureeHeures(10);
        formation.setStatut(StatutFormation.ACTIVE);

        Pageable pageable = PageRequest.of(0, 10);
        when(formationRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(formation), pageable, 1));

        Page<FormationResponse> page = formationService.getFormations(
                CategorieFormation.SOFT_SKILLS, null, null, pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("Leadership", page.getContent().get(0).getTitre());
    }

    @Test
    void getFormationById_whenNotFound_throwsResourceNotFoundException() {
        when(formationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> formationService.getFormationById(99L));
    }

    @Test
    void updateFormation_updatesExistingFormation() {
        Formation existing = new Formation();
        existing.setId(2L);
        existing.setTitre("Ancien titre");
        existing.setStatut(StatutFormation.ACTIVE);

        when(formationRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(formationRepository.save(any(Formation.class))).thenAnswer(inv -> inv.getArgument(0));

        FormationRequest request = new FormationRequest(
                "Nouveau titre",
                "Description mise a jour",
                CategorieFormation.LANGUES,
                NiveauFormation.DEBUTANT,
                20,
                null
        );

        FormationResponse updated = formationService.updateFormation(2L, request);

        assertEquals("Nouveau titre", updated.getTitre());
        assertEquals(CategorieFormation.LANGUES, updated.getCategorie());
        assertEquals(StatutFormation.ACTIVE, updated.getStatut());
    }

    @Test
    void deleteFormation_whenSessionsExist_throwsConflictException() {
        Formation existing = new Formation();
        existing.setId(1L);
        when(formationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sessionRepository.existsByFormationId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> formationService.deleteFormation(1L));
    }

    @Test
    void deleteFormation_whenNoSessions_deletesFormation() {
        Formation existing = new Formation();
        existing.setId(3L);
        when(formationRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(sessionRepository.existsByFormationId(3L)).thenReturn(false);

        formationService.deleteFormation(3L);

        verify(formationRepository).delete(existing);
    }
}
