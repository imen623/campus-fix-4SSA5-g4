package tn.esprit.campusfix.trainingworkshop.control;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.campusfix.trainingworkshop.config.SecurityConfig;
import tn.esprit.campusfix.trainingworkshop.dto.FormationResponse;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceResponse;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;
import tn.esprit.campusfix.trainingworkshop.exception.ConflictException;
import tn.esprit.campusfix.trainingworkshop.exception.ResourceNotFoundException;
import tn.esprit.campusfix.trainingworkshop.service.IFormationService;
import tn.esprit.campusfix.trainingworkshop.service.IInscriptionService;
import tn.esprit.campusfix.trainingworkshop.service.IPresenceService;
import tn.esprit.campusfix.trainingworkshop.service.ISessionService;

@WebMvcTest(controllers = {
        FormationRestController.class,
        SessionRestController.class,
        InscriptionRestController.class,
        PresenceRestController.class
})
@Import(SecurityConfig.class)
class TrainingWorkshopControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IFormationService formationService;

    @MockitoBean
    private ISessionService sessionService;

    @MockitoBean
    private IInscriptionService inscriptionService;

    @MockitoBean
    private IPresenceService presenceService;

    @Test
    void createFormation_returns201AndLocationHeader() throws Exception {
        FormationResponse response = new FormationResponse(
                10L,
                "Spring Cloud",
                "Microservices",
                CategorieFormation.OUTILS,
                NiveauFormation.INTERMEDIAIRE,
                12,
                StatutFormation.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(formationService.createFormation(any())).thenReturn(response);

        String body = """
                {
                  "titre": "Spring Cloud",
                  "description": "Microservices",
                  "categorie": "OUTILS",
                  "niveau": "INTERMEDIAIRE",
                  "dureeHeures": 12
                }
                """;

        mockMvc.perform(post("/api/formations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/formations/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.titre").value("Spring Cloud"));
    }

    @Test
    void createFormation_whenInvalidPayload_returns400ProblemDetail() throws Exception {
        String invalidBody = """
                {
                  "titre": "",
                  "categorie": "OUTILS",
                  "niveau": "DEBUTANT",
                  "dureeHeures": 0
                }
                """;

        mockMvc.perform(post("/api/formations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.titre").exists())
                .andExpect(jsonPath("$.errors.dureeHeures").exists());
    }

    @Test
    void getFormationById_whenMissing_returns404() throws Exception {
        when(formationService.getFormationById(999L))
                .thenThrow(new ResourceNotFoundException("Formation introuvable avec l'identifiant 999"));

        mockMvc.perform(get("/api/formations/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteFormation_whenSessionsExist_returns409() throws Exception {
        doThrow(new ConflictException("Formation liee a des sessions"))
                .when(formationService).deleteFormation(1L);

        mockMvc.perform(delete("/api/formations/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getAndDeletePresence_return200And204() throws Exception {
        PresenceResponse response = new PresenceResponse(
                3L, 1L, 1L, 50L, LocalDate.of(2026, 12, 10), StatutPresence.PRESENT, null);
        when(presenceService.getPresenceById(3L)).thenReturn(response);

        mockMvc.perform(get("/api/presences/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.statut").value("PRESENT"));

        mockMvc.perform(delete("/api/presences/3"))
                .andExpect(status().isNoContent());
        verify(presenceService).deletePresence(3L);
    }
}
