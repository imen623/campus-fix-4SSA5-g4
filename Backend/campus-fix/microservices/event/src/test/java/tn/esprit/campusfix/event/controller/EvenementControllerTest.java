package tn.esprit.campusfix.event.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ResourceNotFoundException;
import tn.esprit.campusfix.event.service.EvenementService;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests WebMvcTest pour EvenementController vérifiant les codes HTTP 201, 400, 404, 409.
 */
@WebMvcTest(controllers = EvenementController.class)
class EvenementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EvenementService evenementService;

    @Test
    @DisplayName("POST /api/events - Code 201 Created avec en-tête Location")
    void creerEvenement_Retourne201() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        EvenementRequest request = new EvenementRequest(
                "Hackathon 2026",
                "Description test",
                now.plusDays(1),
                now.plusDays(2),
                101L,
                5L,
                50
        );

        EvenementResponse response = new EvenementResponse(
                42L,
                request.getTitre(),
                request.getDescription(),
                request.getDateDebut(),
                request.getDateFin(),
                request.getSalleId(),
                request.getOrganisateurId(),
                request.getCapaciteMax(),
                StatutEvenement.BROUILLON
        );

        when(evenementService.creerEvenement(any(EvenementRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/events/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.titre").value("Hackathon 2026"))
                .andExpect(jsonPath("$.statut").value("BROUILLON"));
    }

    @Test
    @DisplayName("POST /api/events - Code 400 Bad Request pour validation échouée (titre vide)")
    void creerEvenement_DonneesInvalides_Retourne400() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        // Titre vide et capaciteMax négative
        EvenementRequest invalidRequest = new EvenementRequest(
                "",
                "Description test",
                now.plusDays(1),
                now.plusDays(2),
                101L,
                5L,
                -5
        );

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.titre").exists());
    }

    @Test
    @DisplayName("GET /api/events/{id} - Code 404 Not Found quand l'événement n'existe pas")
    void obtenirEvenement_NonTrouve_Retourne404() throws Exception {
        when(evenementService.trouverParId(999L))
                .thenThrow(new ResourceNotFoundException("Événement introuvable avec l'identifiant 999"));

        mockMvc.perform(get("/api/events/{id}", 999L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Événement introuvable avec l'identifiant 999"));
    }

    @Test
    @DisplayName("PATCH /api/events/{id}/publish - Code 409 Conflict pour statut incompatible")
    void publierEvenement_ConflitStatut_Retourne409() throws Exception {
        when(evenementService.publierEvenement(eq(1L)))
                .thenThrow(new ConflictException("Impossible de publier un événement ayant le statut ANNULE"));

        mockMvc.perform(patch("/api/events/{id}/publish", 1L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Impossible de publier un événement ayant le statut ANNULE"));
    }

    @Test
    @DisplayName("Les erreurs suivent le format Problem Details, avec l'adresse appelée")
    void erreur_FormatProblemDetails() throws Exception {
        when(evenementService.trouverParId(999L)).thenThrow(new ResourceNotFoundException("Événement introuvable"));

        mockMvc.perform(get("/api/events/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.instance").value("/api/events/999"));
    }

    @Test
    @DisplayName("Un identifiant non numérique ou un JSON illisible retourne 400, pas 500")
    void requeteMalFormee_Retourne400() throws Exception {
        mockMvc.perform(get("/api/events/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.instance").value("/api/events/abc"))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content("{ titre"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Une erreur imprévue retourne 500 sans dévoiler sa cause")
    void erreurImprevue_Retourne500SansDetailTechnique() throws Exception {
        when(evenementService.trouverParId(1L)).thenThrow(new IllegalStateException("jdbc:mysql://interne"));

        mockMvc.perform(get("/api/events/{id}", 1L))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Une erreur interne est survenue"));
    }
}
