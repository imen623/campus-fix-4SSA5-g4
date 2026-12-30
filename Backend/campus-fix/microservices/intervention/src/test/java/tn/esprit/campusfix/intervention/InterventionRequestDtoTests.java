package tn.esprit.campusfix.intervention;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.campusfix.intervention.client.UserClient;
import tn.esprit.campusfix.intervention.domain.Code;
import tn.esprit.campusfix.intervention.domain.Element;
import tn.esprit.campusfix.intervention.domain.ElementInspection;
import tn.esprit.campusfix.intervention.domain.Inspection;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.RapportIntervention;
import tn.esprit.campusfix.intervention.domain.ResultatInspection;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.repository.CodeRepository;
import tn.esprit.campusfix.intervention.repository.ElementInspectionRepository;
import tn.esprit.campusfix.intervention.repository.ElementRepository;
import tn.esprit.campusfix.intervention.repository.InspectionRepository;
import tn.esprit.campusfix.intervention.repository.InterventionRepository;
import tn.esprit.campusfix.intervention.repository.RapportInterventionRepository;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:intervention-request-dto;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class InterventionRequestDtoTests {

    private static final String TOKEN = "admin-request-dto-test";
    private static final long CLIENT_ID = 9_999_991L;
    private static final long UNKNOWN_ID = 9_999_992L;
    private static final String FORGED_CREATION = "1900-01-01T00:00:00";
    private static final String FORGED_UPDATE = "1901-01-01T00:00:00";
    private static final LocalDateTime BUSINESS_DATE = LocalDateTime.of(2027, 2, 10, 9, 0);
    private static final LocalDateTime PARENT_CREATION = LocalDateTime.of(2026, 1, 1, 9, 0);

    @Autowired private MockMvc mvc;
    @Autowired private JsonMapper jsonMapper;
    @Autowired private InterventionRepository interventionRepository;
    @Autowired private InspectionRepository inspectionRepository;
    @Autowired private RapportInterventionRepository rapportRepository;
    @Autowired private ElementRepository elementRepository;
    @Autowired private CodeRepository codeRepository;
    @Autowired private ElementInspectionRepository elementInspectionRepository;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RabbitTemplate rabbitTemplate;
    @MockitoBean private UserClient userClient;

    private LocalDateTime requestLowerBound;

    @BeforeEach
    void prepareDatabaseAndAuthentication() {
        elementInspectionRepository.deleteAll();
        rapportRepository.deleteAll();
        inspectionRepository.deleteAll();
        codeRepository.deleteAll();
        elementRepository.deleteAll();
        interventionRepository.deleteAll();
        clearInvocations(rabbitTemplate, userClient);
        requestLowerBound = LocalDateTime.now().minusSeconds(1);
        // Le decodeur est simule ; les DTO, controleurs, transactions et repositories sont reels.
        when(jwtDecoder.decode(TOKEN)).thenReturn(Jwt.withTokenValue(TOKEN)
                .header("typ", "JWT").subject("request-dto-admin")
                .issuedAt(Instant.now().minusSeconds(10)).expiresAt(Instant.now().plusSeconds(600))
                .claim("realm_access", Map.of("roles", List.of("ADMIN"))).build());
    }

    @Test
    void codePostAndPutKeepJsonContractAndServerManagedFields() throws Exception {
        create("codes", decorated(fields("valeur", "C-01", "description", "Code initial")));
        Code created = only(codeRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertServerDates(created.getDateCreation(), created.getDateMiseAJour());

        update("codes", created.getId(), decorated(fields("valeur", "C-02", "description", "Code modifie")));

        Code updated = only(codeRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getValeur()).isEqualTo("C-02");
        assertThat(updated.getDescription()).isEqualTo("Code modifie");
        assertThat(updated.getDateCreation()).isEqualTo(created.getDateCreation());
        assertServerDates(updated.getDateCreation(), updated.getDateMiseAJour());
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @Test
    void elementPostAndPutKeepJsonContractAndServerManagedFields() throws Exception {
        create("elements", decorated(fields("description", "Element initial")));
        Element created = only(elementRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertServerDates(created.getDateCreation(), created.getDateMiseAJour());

        update("elements", created.getId(), decorated(fields("description", "Element modifie")));

        Element updated = only(elementRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getDescription()).isEqualTo("Element modifie");
        assertThat(updated.getDateCreation()).isEqualTo(created.getDateCreation());
        assertServerDates(updated.getDateCreation(), updated.getDateMiseAJour());
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @Test
    void interventionPostAndPutKeepOmittedAndNullStatusSemantics() throws Exception {
        create("interventions", interventionBody("Intervention initiale"));
        Intervention created = only(interventionRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertThat(created.getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        assertThat(created.getDatePlanifiee()).isEqualTo(BUSINESS_DATE);
        assertServerDates(created.getDateCreation(), created.getDateMiseAJour());

        Map<String, Object> started = interventionBody("Intervention demarree");
        started.put("statut", "EN_COURS");
        update("interventions", created.getId(), started);
        assertThat(interventionRepository.findById(created.getId()).orElseThrow().getStatut())
                .isEqualTo(StatutIntervention.EN_COURS);
        verify(rabbitTemplate).convertAndSend(eq("interventionQueue"), anyString());

        Map<String, Object> explicitNull = interventionBody("Intervention sans changement de statut");
        explicitNull.put("statut", null);
        update("interventions", created.getId(), explicitNull);
        Intervention unchangedStatus = only(interventionRepository.findAll());
        assertThat(unchangedStatus.getStatut()).isEqualTo(StatutIntervention.EN_COURS);
        assertThat(unchangedStatus.getDescription()).isEqualTo("Intervention sans changement de statut");

        // Avant les DTO, un statut omis sur PUT prenait la valeur PLANIFIEE du constructeur JPA.
        update("interventions", created.getId(), interventionBody("Intervention replanifiee"));
        Intervention updated = only(interventionRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        assertThat(updated.getDescription()).isEqualTo("Intervention replanifiee");
        assertThat(updated.getDateCreation()).isEqualTo(created.getDateCreation());
        assertServerDates(updated.getDateCreation(), updated.getDateMiseAJour());
        verifyNoMoreInteractions(rabbitTemplate);
        verifyNoInteractions(userClient);
    }

    @Test
    void inspectionPostAndPutResolveOnlyParentIdsAndProtectServerDates() throws Exception {
        Intervention firstParent = parentIntervention("Parent inspection initial");
        Intervention nextParent = parentIntervention("Parent inspection suivant");
        create("inspections", inspectionBody(firstParent.getId(), "Inspection initiale"));
        Inspection created = only(inspectionRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertThat(created.getIntervention().getId()).isEqualTo(firstParent.getId());
        assertServerDates(created.getDateCreation(), created.getDateMiseAJour());

        Map<String, Object> body = inspectionBody(nextParent.getId(), "Inspection modifiee");
        body.put("resultat", "NON_CONFORME");
        body.put("dateInspection", BUSINESS_DATE.plusHours(1).toString());
        update("inspections", created.getId(), body);

        Inspection updated = only(inspectionRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getIntervention().getId()).isEqualTo(nextParent.getId());
        assertThat(updated.getDescription()).isEqualTo("Inspection modifiee");
        assertThat(updated.getResultat()).isEqualTo(ResultatInspection.NON_CONFORME);
        assertThat(updated.getDateInspection()).isEqualTo(BUSINESS_DATE.plusHours(1));
        assertThat(updated.getDateCreation()).isEqualTo(created.getDateCreation());
        assertServerDates(updated.getDateCreation(), updated.getDateMiseAJour());
        assertInterventionParentUnchanged(firstParent);
        assertInterventionParentUnchanged(nextParent);
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @Test
    void rapportPostAndPutResolveParentIdsWithoutChangingParents() throws Exception {
        Intervention firstParent = parentIntervention("Parent rapport initial");
        Intervention nextParent = parentIntervention("Parent rapport suivant");
        ZoneId reportZone = ZoneId.of("Africa/Tunis");
        LocalDateTime reportCreationLowerBound = LocalDateTime.now(reportZone).minusSeconds(1);
        create("rapports", rapportBody(firstParent.getId(), "Travaux initiaux"));
        RapportIntervention created = only(rapportRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertThat(created.getIntervention().getId()).isEqualTo(firstParent.getId());
        assertThat(created.getDateRapport()).isNotNull()
                .isBetween(reportCreationLowerBound, LocalDateTime.now(reportZone).plusSeconds(1));

        Map<String, Object> body = rapportBody(nextParent.getId(), "Travaux modifies");
        body.put("dateRapport", BUSINESS_DATE.plusDays(1).toString());
        body.put("resultat", "Reparation terminee");
        body.put("remarques", "Remarque modifiee");
        update("rapports", created.getId(), body);

        RapportIntervention updated = only(rapportRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getIntervention().getId()).isEqualTo(nextParent.getId());
        assertThat(updated.getTravauxEffectues()).isEqualTo("Travaux modifies");
        // La date est definie par le serveur a la creation et reste immuable sur PUT.
        assertThat(updated.getDateRapport()).isEqualTo(created.getDateRapport());
        assertThat(updated.getResultat()).isEqualTo("Reparation terminee");
        assertThat(updated.getRemarques()).isEqualTo("Remarque modifiee");
        assertInterventionParentUnchanged(firstParent);
        assertInterventionParentUnchanged(nextParent);
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @Test
    void elementInspectionPostAndPutResolveAllThreeReferencesWithoutChangingParents() throws Exception {
        ParentReferences first = parentReferences("initial");
        ParentReferences next = parentReferences("suivant");
        create("elements-inspection", elementInspectionBody(first, "Valeur initiale", true));
        ElementInspection created = only(elementInspectionRepository.findAll());
        assertThat(created.getId()).isNotEqualTo(CLIENT_ID);
        assertElementInspectionReferences(created, first);

        update("elements-inspection", created.getId(), elementInspectionBody(next, "Valeur modifiee", false));

        ElementInspection updated = only(elementInspectionRepository.findAll());
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getValeur()).isEqualTo("Valeur modifiee");
        assertThat(updated.getConformite()).isFalse();
        assertThat(updated.getRemarque()).isEqualTo("Remarque de Valeur modifiee");
        assertElementInspectionReferences(updated, next);
        assertReferenceParentsUnchanged(first);
        assertReferenceParentsUnchanged(next);
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"inspections", "rapports"})
    void interventionReferencesKeep400And404AndRollBackFailedWrites(String resource) throws Exception {
        Intervention parent = parentIntervention("Parent de validation");
        Map<String, Object> valid = resource.equals("inspections")
                ? inspectionBody(parent.getId(), "Inspection initiale")
                : rapportBody(parent.getId(), "Travaux initiaux");
        Map<String, Object> missing = new LinkedHashMap<>(valid);
        missing.remove("intervention");
        Map<String, Object> unknown = new LinkedHashMap<>(valid);
        unknown.put("intervention", parentReference(UNKNOWN_ID));

        expectWrite(post("/api/" + resource), missing, 400);
        expectWrite(post("/api/" + resource), unknown, 404);
        assertThat(resource.equals("inspections") ? inspectionRepository.count() : rapportRepository.count()).isZero();

        create(resource, valid);
        Long id = resource.equals("inspections") ? only(inspectionRepository.findAll()).getId()
                : only(rapportRepository.findAll()).getId();
        String editableField = resource.equals("inspections") ? "description" : "travauxEffectues";
        missing.put(editableField, "Ne doit pas etre enregistre");
        unknown.put(editableField, "Ne doit pas etre enregistre");
        expectWrite(put("/api/" + resource + "/{id}", id), missing, 400);
        expectWrite(put("/api/" + resource + "/{id}", id), unknown, 404);

        if (resource.equals("inspections")) {
            Inspection saved = only(inspectionRepository.findAll());
            assertThat(saved.getDescription()).isEqualTo("Inspection initiale");
            assertThat(saved.getIntervention().getId()).isEqualTo(parent.getId());
        } else {
            RapportIntervention saved = only(rapportRepository.findAll());
            assertThat(saved.getTravauxEffectues()).isEqualTo("Travaux initiaux");
            assertThat(saved.getIntervention().getId()).isEqualTo(parent.getId());
        }
        assertInterventionParentUnchanged(parent);
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"inspection", "element", "code"})
    void elementInspectionReferencesKeep400And404AndRollBackFailedWrites(String reference) throws Exception {
        ParentReferences parents = parentReferences("validation");
        Map<String, Object> valid = elementInspectionBody(parents, "Valeur initiale", true);
        Map<String, Object> missing = new LinkedHashMap<>(valid);
        missing.remove(reference);
        Map<String, Object> unknown = new LinkedHashMap<>(valid);
        unknown.put(reference, parentReference(UNKNOWN_ID));

        expectWrite(post("/api/elements-inspection"), missing, 400);
        expectWrite(post("/api/elements-inspection"), unknown, 404);
        assertThat(elementInspectionRepository.count()).isZero();
        create("elements-inspection", valid);
        Long id = only(elementInspectionRepository.findAll()).getId();
        missing.put("valeur", "Ne doit pas etre enregistre");
        missing.put("conformite", false);
        unknown.put("valeur", "Ne doit pas etre enregistre");
        unknown.put("conformite", false);
        expectWrite(put("/api/elements-inspection/{id}", id), missing, 400);
        expectWrite(put("/api/elements-inspection/{id}", id), unknown, 404);

        ElementInspection saved = only(elementInspectionRepository.findAll());
        assertThat(saved.getValeur()).isEqualTo("Valeur initiale");
        assertThat(saved.getConformite()).isTrue();
        assertElementInspectionReferences(saved, parents);
        assertReferenceParentsUnchanged(parents);
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    private void create(String resource, Map<String, Object> body) throws Exception {
        expectWrite(post("/api/" + resource), body, 201);
    }

    private void update(String resource, Long id, Map<String, Object> body) throws Exception {
        expectWrite(put("/api/" + resource + "/{id}", id), body, 200);
    }

    private void expectWrite(MockHttpServletRequestBuilder request, Map<String, Object> body,
            int expectedStatus) throws Exception {
        mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body)))
                .andExpect(status().is(expectedStatus));
    }

    private Map<String, Object> interventionBody(String description) {
        return decorated(fields("datePlanifiee", BUSINESS_DATE.toString(), "description", description,
                "signalementId", 42L, "equipementId", 1L, "demandeurId", 2L, "technicienAffecteId", 7L));
    }

    private Map<String, Object> inspectionBody(Long parentId, String description) {
        return decorated(fields("dateInspection", BUSINESS_DATE.toString(), "description", description,
                "resultat", "CONFORME", "intervention", parentReference(parentId)));
    }

    private Map<String, Object> rapportBody(Long parentId, String travaux) {
        return decorated(fields("dateRapport", BUSINESS_DATE.toString(), "travauxEffectues", travaux,
                "resultat", "Resultat initial", "remarques", "Remarque initiale",
                "intervention", parentReference(parentId)));
    }

    private Map<String, Object> elementInspectionBody(ParentReferences parents, String valeur, boolean conforme) {
        return decorated(fields("valeur", valeur, "conformite", conforme, "remarque", "Remarque de " + valeur,
                "inspection", parentReference(parents.inspection().getId()),
                "element", parentReference(parents.element().getId()), "code", parentReference(parents.code().getId())));
    }

    private Map<String, Object> decorated(Map<String, Object> body) {
        body.put("id", CLIENT_ID);
        body.put("dateCreation", FORGED_CREATION);
        body.put("dateMiseAJour", FORGED_UPDATE);
        body.put("champInconnu", "Ignore pour compatibilite avec les anciens JSON");
        return body;
    }

    private Map<String, Object> parentReference(Long id) {
        return fields("id", id, "description", "Ne doit pas modifier le parent", "valeur", "INJECTE",
                "statut", "ANNULEE", "resultat", "NON_CONFORME", "technicienAffecteId", UNKNOWN_ID,
                "dateCreation", FORGED_CREATION, "dateMiseAJour", FORGED_UPDATE,
                "intervention", fields("id", UNKNOWN_ID));
    }

    private Map<String, Object> fields(Object... entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < entries.length; index += 2) {
            result.put((String) entries[index], entries[index + 1]);
        }
        return result;
    }

    private Intervention parentIntervention(String description) {
        Intervention value = new Intervention();
        value.setDescription(description);
        value.setDatePlanifiee(BUSINESS_DATE);
        value.setSignalementId(42L);
        value.setEquipementId(1L);
        value.setDemandeurId(2L);
        value.setTechnicienAffecteId(7L);
        value.setDateCreation(PARENT_CREATION);
        value.setDateMiseAJour(PARENT_CREATION);
        return interventionRepository.save(value);
    }

    private ParentReferences parentReferences(String label) {
        Intervention intervention = parentIntervention("Intervention " + label);
        Inspection inspection = new Inspection();
        inspection.setIntervention(intervention);
        inspection.setDateInspection(BUSINESS_DATE);
        inspection.setDescription("Inspection " + label);
        inspection.setResultat(ResultatInspection.CONFORME);
        inspection.setDateCreation(PARENT_CREATION);
        inspection.setDateMiseAJour(PARENT_CREATION);
        inspection = inspectionRepository.save(inspection);

        Element element = new Element();
        element.setDescription("Element " + label);
        element.setDateCreation(PARENT_CREATION);
        element.setDateMiseAJour(PARENT_CREATION);
        element = elementRepository.save(element);

        Code code = new Code();
        code.setValeur("C-" + label);
        code.setDescription("Code " + label);
        code.setDateCreation(PARENT_CREATION);
        code.setDateMiseAJour(PARENT_CREATION);
        return new ParentReferences(intervention, inspection, element, codeRepository.save(code));
    }

    private void assertServerDates(LocalDateTime creation, LocalDateTime modification) {
        assertThat(creation).isNotNull().isAfter(requestLowerBound);
        assertThat(modification).isNotNull().isAfter(requestLowerBound);
    }

    private void assertInterventionParentUnchanged(Intervention expected) {
        Intervention saved = interventionRepository.findById(expected.getId()).orElseThrow();
        assertThat(saved.getDescription()).isEqualTo(expected.getDescription());
        assertThat(saved.getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        assertThat(saved.getTechnicienAffecteId()).isEqualTo(7L);
        assertThat(saved.getDateCreation()).isEqualTo(PARENT_CREATION);
        assertThat(saved.getDateMiseAJour()).isEqualTo(PARENT_CREATION);
    }

    private void assertElementInspectionReferences(ElementInspection value, ParentReferences expected) {
        assertThat(value.getInspection().getId()).isEqualTo(expected.inspection().getId());
        assertThat(value.getElement().getId()).isEqualTo(expected.element().getId());
        assertThat(value.getCode().getId()).isEqualTo(expected.code().getId());
    }

    private void assertReferenceParentsUnchanged(ParentReferences expected) {
        assertInterventionParentUnchanged(expected.intervention());
        Inspection inspection = inspectionRepository.findById(expected.inspection().getId()).orElseThrow();
        assertThat(inspection.getDescription()).isEqualTo(expected.inspection().getDescription());
        assertThat(inspection.getResultat()).isEqualTo(ResultatInspection.CONFORME);
        assertThat(inspection.getIntervention().getId()).isEqualTo(expected.intervention().getId());
        assertThat(inspection.getDateCreation()).isEqualTo(PARENT_CREATION);
        assertThat(inspection.getDateMiseAJour()).isEqualTo(PARENT_CREATION);

        Element element = elementRepository.findById(expected.element().getId()).orElseThrow();
        assertThat(element.getDescription()).isEqualTo(expected.element().getDescription());
        assertThat(element.getDateCreation()).isEqualTo(PARENT_CREATION);
        Code code = codeRepository.findById(expected.code().getId()).orElseThrow();
        assertThat(code.getDescription()).isEqualTo(expected.code().getDescription());
        assertThat(code.getValeur()).isEqualTo(expected.code().getValeur());
        assertThat(code.getDateCreation()).isEqualTo(PARENT_CREATION);
    }

    private <T> T only(List<T> values) {
        assertThat(values).hasSize(1);
        return values.get(0);
    }

    private record ParentReferences(Intervention intervention, Inspection inspection, Element element, Code code) {
    }
}
