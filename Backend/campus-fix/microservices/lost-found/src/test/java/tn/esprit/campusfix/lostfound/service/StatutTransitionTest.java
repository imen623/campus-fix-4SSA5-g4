package tn.esprit.campusfix.lostfound.service;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.campusfix.lostfound.client.IntegrationClientService;
import tn.esprit.campusfix.lostfound.dto.request.DeclarationRequestDTO;
import tn.esprit.campusfix.lostfound.dto.request.DeclarationStatutUpdateDTO;
import tn.esprit.campusfix.lostfound.entity.*;
import tn.esprit.campusfix.lostfound.exception.BusinessRuleException;
import tn.esprit.campusfix.lostfound.messaging.LostFoundEventProducer;
import tn.esprit.campusfix.lostfound.repository.DeclarationRepository;
import tn.esprit.campusfix.lostfound.repository.ReclamationRepository;
import tn.esprit.campusfix.lostfound.service.impl.DeclarationServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatutTransitionTest {

    @Mock
    private DeclarationRepository declarationRepository;
    @Mock
    private ReclamationRepository reclamationRepository;
    @Mock
    private IntegrationClientService integrationClientService;
    @Mock
    private LostFoundEventProducer eventProducer;
    @InjectMocks
    private DeclarationServiceImpl declarationService;

    private Declaration declaration(StatutDeclaration statut) {
        Declaration d = Declaration.builder().id(1L).titre("Clés").userId(1L)
                .typeDeclaration(TypeDeclaration.TROUVE).statut(statut).build();
        when(declarationRepository.findById(1L)).thenReturn(Optional.of(d));
        return d;
    }

    private static DeclarationRequestDTO request(TypeDeclaration type) {
        return DeclarationRequestDTO.builder().titre("Clés").categorie(CategorieObjet.CLE)
                .typeDeclaration(type).userId(1L).build();
    }

    @ParameterizedTest
    @CsvSource({"RESOLU,EN_ATTENTE", "RESOLU,FERME", "ARCHIVE,EN_ATTENTE", "ARCHIVE,RESOLU", "FERME,RESOLU"})
    @DisplayName("Transition interdite → BusinessRuleException, statut inchangé")
    void forbiddenTransitions(StatutDeclaration from, StatutDeclaration to) {
        Declaration d = declaration(from);
        DeclarationStatutUpdateDTO dto = new DeclarationStatutUpdateDTO(to);
        assertThrows(BusinessRuleException.class, () -> declarationService.updateStatut(1L, dto));
        assertEquals(from, d.getStatut());
        verify(declarationRepository, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({"EN_ATTENTE,RESOLU", "EN_ATTENTE,FERME", "FERME,EN_ATTENTE", "RESOLU,ARCHIVE", "RESOLU,RESOLU"})
    @DisplayName("Transition autorisée")
    void allowedTransitions(StatutDeclaration from, StatutDeclaration to) {
        declaration(from);
        when(declarationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        assertEquals(to, declarationService.updateStatut(1L, new DeclarationStatutUpdateDTO(to)).getStatut());
    }

    @Test
    @DisplayName("Restituer un objet rejette les réclamations encore en attente")
    void resolvingRejectsPendingClaims() {
        declaration(StatutDeclaration.EN_ATTENTE);
        Reclamation pending = Reclamation.builder().id(9L).statut(StatutReclamation.EN_ATTENTE).build();
        when(reclamationRepository.findByDeclarationIdAndStatut(1L, StatutReclamation.EN_ATTENTE)).thenReturn(List.of(pending));
        when(declarationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        declarationService.updateStatut(1L, new DeclarationStatutUpdateDTO(StatutDeclaration.RESOLU));
        assertEquals(StatutReclamation.REJETEE, pending.getStatut());
        verify(eventProducer).publishObjetRestitue(any(), isNull());
    }

    @Test
    @DisplayName("Déclaration restituée ou type avec réclamations → modification refusée")
    void forbiddenUpdates() {
        declaration(StatutDeclaration.RESOLU);
        assertThrows(BusinessRuleException.class,
                () -> declarationService.updateDeclaration(1L, request(TypeDeclaration.TROUVE)));

        declaration(StatutDeclaration.EN_ATTENTE);
        when(reclamationRepository.findByDeclarationId(1L)).thenReturn(List.of(new Reclamation()));
        assertThrows(BusinessRuleException.class,
                () -> declarationService.updateDeclaration(1L, request(TypeDeclaration.PERDU)));
    }

    @Test
    @DisplayName("Date future et identifiants négatifs refusés par la validation")
    void beanValidation() {
        DeclarationRequestDTO dto = request(TypeDeclaration.PERDU);
        dto.setUserId(-5L);
        dto.setSalleId(0L);
        dto.setDateEvenement(LocalDate.now().plusDays(1));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertEquals(3, validator.validate(dto).size());
        }
    }
}
