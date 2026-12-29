package tn.esprit.campusfix.intervention;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.intervention.control.CodeRestController;
import tn.esprit.campusfix.intervention.control.ElementInspectionRestController;
import tn.esprit.campusfix.intervention.control.ElementRestController;
import tn.esprit.campusfix.intervention.control.InspectionRestController;
import tn.esprit.campusfix.intervention.control.InterventionRestController;
import tn.esprit.campusfix.intervention.control.RapportInterventionRestController;
import tn.esprit.campusfix.intervention.dto.request.InterventionRequest;
import tn.esprit.campusfix.intervention.exception.InterventionExceptionHandler;
import tn.esprit.campusfix.intervention.mapper.RequestEntityMapper;
import tn.esprit.campusfix.intervention.service.CodeService;
import tn.esprit.campusfix.intervention.service.ElementInspectionService;
import tn.esprit.campusfix.intervention.service.ElementService;
import tn.esprit.campusfix.intervention.service.InspectionService;
import tn.esprit.campusfix.intervention.service.InterventionService;
import tn.esprit.campusfix.intervention.service.RappelsInterventionService;
import tn.esprit.campusfix.intervention.service.RapportInterventionService;
import tn.esprit.campusfix.intervention.service.TechnicienConnecteService;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Focused MVC checks: no database, broker, discovery server, or existing test suite. */
class InterventionInputValidationTests {

    private final JsonMapper json = JsonMapper.builder().build();
    private MockMvc mvc;
    private LocalValidatorFactoryBean validator;
    private InterventionService interventions;
    private ElementService elements;
    private ElementInspectionService inspectionElements;
    private Object[] businessServices;

    @BeforeEach
    void configureMvcValidation() {
        interventions = mock(InterventionService.class);
        elements = mock(ElementService.class);
        inspectionElements = mock(ElementInspectionService.class);
        CodeService codes = mock(CodeService.class);
        InspectionService inspections = mock(InspectionService.class);
        RapportInterventionService reports = mock(RapportInterventionService.class);
        TechnicienConnecteService technician = mock(TechnicienConnecteService.class);
        RappelsInterventionService reminders = mock(RappelsInterventionService.class);
        businessServices = new Object[] {interventions, elements, inspectionElements, codes,
                inspections, reports, technician, reminders};
        RequestEntityMapper mapper = new RequestEntityMapper();
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(
                new InterventionRestController(interventions, technician, reminders, mapper),
                new CodeRestController(codes, mapper), new ElementRestController(elements, mapper),
                new InspectionRestController(inspections, mapper),
                new RapportInterventionRestController(reports, mapper),
                new ElementInspectionRestController(inspectionElements, mapper))
                .setValidator(validator)
                .setControllerAdvice(new InterventionExceptionHandler())
                .build();
    }

    @AfterEach
    void closeValidator() {
        validator.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"interventions", "inspections", "rapports", "codes", "elements", "elements-inspection"})
    void invalidPostIsRejectedBeforeBusinessServices(String resource) throws Exception {
        mvc.perform(post("/api/" + resource).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isNotEmpty());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @ValueSource(strings = {"interventions", "inspections", "rapports", "codes", "elements", "elements-inspection"})
    void invalidPutIsRejectedBeforeBusinessServices(String resource) throws Exception {
        mvc.perform(put("/api/" + resource + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isNotEmpty());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @ValueSource(strings = {"signalementId", "equipementId", "demandeurId", "technicienAffecteId"})
    void externalIdsMustBePositive(String field) throws Exception {
        Map<String, Object> body = validBody("interventions");
        body.put(field, 0);
        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @CsvSource({"inspections,intervention", "rapports,intervention",
            "elements-inspection,inspection", "elements-inspection,element", "elements-inspection,code"})
    void nestedReferenceIdsAreValidated(String resource, String reference) throws Exception {
        Map<String, Object> body = validBody(resource);
        body.put(reference, Map.of("id", -1));
        mvc.perform(post("/api/" + resource).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['" + reference + ".id']").exists());
        verifyNoInteractions(businessServices);
    }

    @Test
    void missingNestedIdIsReportedAsAFieldError() throws Exception {
        Map<String, Object> body = validBody("inspections");
        body.put("intervention", Map.of());
        mvc.perform(post("/api/inspections").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['intervention.id']").exists());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @CsvSource({"codes,valeur,256", "elements,description,2001"})
    void stringsRespectDatabaseColumnLengths(String resource, String field, int length) throws Exception {
        Map<String, Object> body = validBody(resource);
        body.put(field, "x".repeat(length));
        mvc.perform(post("/api/" + resource).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(businessServices);
    }

    @Test
    void blankRequiredTextIsRejected() throws Exception {
        mvc.perform(post("/api/elements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @CsvSource({"datePlanifiee,not-a-date", "statut,UNKNOWN"})
    void invalidJsonDatesAndEnumsHaveSafeProblemDetails(String field, String value) throws Exception {
        Map<String, Object> body = validBody("interventions");
        body.put(field, value);
        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").isNotEmpty());
        verifyNoInteractions(businessServices);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{"})
    void absentOrMalformedJsonReturns400(String body) throws Exception {
        mvc.perform(post("/api/elements").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(businessServices);
    }

    @Test
    void invalidPathAndStatusParameterReturn400() throws Exception {
        mvc.perform(get("/api/interventions/not-a-number"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(patch("/api/interventions/1/status").param("statut", "UNKNOWN"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(businessServices);
    }

    @Test
    void persistenceConflictDoesNotExposeDatabaseDetails() throws Exception {
        when(elements.addElement(any())).thenThrow(new DataIntegrityViolationException("SQL secret_table constraint"));
        String response = mvc.perform(post("/api/elements").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(validBody("elements"))))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("secret_table", "constraint", "trace");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 409, 502, 503})
    void existingBusinessHttpStatusesArePreserved(int code) throws Exception {
        when(interventions.retrieveIntervention(1L)).thenThrow(
                new ResponseStatusException(HttpStatus.valueOf(code), "Erreur métier contrôlée"));
        mvc.perform(get("/api/interventions/1"))
                .andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.detail").value("Erreur métier contrôlée"));
    }

    @Test
    void falseConformityAndOptionalRemarkRemainValid() throws Exception {
        when(inspectionElements.addElementInspection(any())).thenAnswer(invocation -> invocation.getArgument(0));
        mvc.perform(post("/api/elements-inspection").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(validBody("elements-inspection"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conformite").value(false));
        verify(inspectionElements).addElementInspection(any());
    }

    @Test
    void optionalInterventionStatusAndTechnicianRemainValid() {
        InterventionRequest body = new InterventionRequest();
        body.setDatePlanifiee(LocalDateTime.of(2026, 12, 1, 9, 0));
        body.setDescription("Intervention planifiée");
        body.setSignalementId(1L);
        body.setEquipementId(2L);
        body.setDemandeurId(3L);
        body.setStatut(null);
        body.setTechnicienAffecteId(null);
        assertThat(validator.validate(body)).isEmpty();
    }

    private Map<String, Object> validBody(String resource) {
        Map<String, Object> body = new LinkedHashMap<>();
        switch (resource) {
            case "codes" -> body.putAll(Map.of("valeur", "C-01", "description", "Code valide"));
            case "elements" -> body.put("description", "Élément valide");
            case "interventions" -> body.putAll(Map.of("datePlanifiee", "2026-12-01T09:00:00",
                    "description", "Intervention valide", "signalementId", 1, "equipementId", 2, "demandeurId", 3));
            case "inspections" -> body.putAll(Map.of("dateInspection", "2026-12-01T09:00:00",
                    "description", "Inspection valide", "resultat", "CONFORME", "intervention", Map.of("id", 1)));
            case "rapports" -> body.putAll(Map.of("dateRapport", "2026-12-01T09:00:00",
                    "travauxEffectues", "Travaux réalisés", "resultat", "Conforme", "intervention", Map.of("id", 1)));
            case "elements-inspection" -> body.putAll(Map.of("valeur", "Valeur valide", "conformite", false,
                    "inspection", Map.of("id", 1), "element", Map.of("id", 2), "code", Map.of("id", 3)));
            default -> throw new IllegalArgumentException("Ressource de test inconnue");
        }
        return body;
    }
}
