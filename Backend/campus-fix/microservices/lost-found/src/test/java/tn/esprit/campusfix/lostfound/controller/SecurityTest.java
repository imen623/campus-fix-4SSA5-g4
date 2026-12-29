package tn.esprit.campusfix.lostfound.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.campusfix.lostfound.JwtTestConfig;
import tn.esprit.campusfix.lostfound.entity.*;
import tn.esprit.campusfix.lostfound.repository.DeclarationRepository;
import tn.esprit.campusfix.lostfound.repository.ReclamationRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** En mode mock, l'utilisateur connecté porte l'identifiant 1 (integration.mock-user-id). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(JwtTestConfig.class)
class SecurityTest {

    private static final String GESTIONNAIRE = "GESTIONNAIRE_OBJETS_TROUVES";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private DeclarationRepository declarations;
    @Autowired
    private ReclamationRepository reclamations;

    private Long mine;
    private Long other;

    @BeforeEach
    void setUp() {
        declarations.deleteAll();
        mine = found(1L);
        other = found(2L);
    }

    private Long found(Long userId) {
        return declarations.save(Declaration.builder().titre("Clés").categorie(CategorieObjet.CLE)
                .typeDeclaration(TypeDeclaration.TROUVE).statut(StatutDeclaration.EN_ATTENTE).userId(userId).build()).getId();
    }

    private Long claim(Long declarationId, Long userId) {
        return reclamations.save(Reclamation.builder().declaration(declarations.getReferenceById(declarationId))
                .userId(userId).statut(StatutReclamation.EN_ATTENTE).build()).getId();
    }

    private ResultActions as(String role, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + role));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String declaration(String extra) {
        return "{\"titre\":\"Sac\",\"categorie\":\"SAC\",\"typeDeclaration\":\"TROUVE\"" + extra + "}";
    }

    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/swagger-ui/index.html", "/actuator/health"})
    @DisplayName("Swagger et health restent publics")
    void publicEndpoints(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/declarations", "/api/reclamations/1", "/api/users/1/declarations", "/actuator/metrics"})
    @DisplayName("Sans jeton ou avec un jeton invalide → 401")
    void anonymousIsRejected(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        as("invalide", get(url)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("L'auteur est déduit du JWT, seul un ADMIN peut en désigner un autre")
    void authorComesFromToken() throws Exception {
        as("ETUDIANT", json(post("/api/declarations"), declaration("")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(1));
        for (String role : new String[]{"ETUDIANT", GESTIONNAIRE}) {
            as(role, json(post("/api/declarations"), declaration(",\"userId\":2"))).andExpect(status().isForbidden());
        }
        as("ADMIN", json(post("/api/declarations"), declaration(",\"userId\":2")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(2));
        as("ETUDIANT", json(post("/api/reclamations"), "{\"declarationId\":" + other + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(1));
    }

    @Test
    @DisplayName("Modifier, clôturer ou supprimer : auteur ou gestionnaire uniquement")
    void ownershipOnDeclarations() throws Exception {
        as("ETUDIANT", json(put("/api/declarations/" + other), declaration(""))).andExpect(status().isForbidden());
        as("ETUDIANT", json(patch("/api/declarations/" + other + "/statut"), "{\"statut\":\"FERME\"}"))
                .andExpect(status().isForbidden());
        as("ETUDIANT", delete("/api/declarations/" + other)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        as("ETUDIANT", delete("/api/declarations/" + mine)).andExpect(status().isNoContent());
        as(GESTIONNAIRE, delete("/api/declarations/" + other)).andExpect(status().isNoContent());
        as("ETUDIANT", delete("/api/declarations/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Seul le gestionnaire traite une réclamation")
    void onlyStaffDecidesOnClaims() throws Exception {
        Long id = claim(mine, 5L);
        for (String role : new String[]{"ETUDIANT", "TECHNICIEN"}) {
            as(role, json(patch("/api/reclamations/" + id + "/statut"), "{\"statut\":\"ACCEPTEE\"}"))
                    .andExpect(status().isForbidden());
        }
        as(GESTIONNAIRE, json(patch("/api/reclamations/" + id + "/statut"), "{\"statut\":\"ACCEPTEE\"}"))
                .andExpect(status().isOk());
        as("ETUDIANT", get("/api/declarations/" + mine)).andExpect(jsonPath("$.statut").value("RESOLU"));
    }

    @Test
    @DisplayName("Les réclamations ne sont lisibles que par les intéressés")
    void claimsArePrivate() throws Exception {
        Long foreign = claim(other, 5L);
        as("ETUDIANT", get("/api/reclamations/" + foreign)).andExpect(status().isForbidden());
        as("ETUDIANT", get("/api/declarations/" + other + "/reclamations")).andExpect(status().isForbidden());
        as("ETUDIANT", get("/api/users/5/reclamations")).andExpect(status().isForbidden());
        as("ETUDIANT", get("/api/users/1/reclamations")).andExpect(status().isOk());
        as("ETUDIANT", get("/api/reclamations/" + claim(mine, 6L))).andExpect(status().isOk());
        as(GESTIONNAIRE, get("/api/reclamations/" + foreign)).andExpect(status().isOk());
    }
}
