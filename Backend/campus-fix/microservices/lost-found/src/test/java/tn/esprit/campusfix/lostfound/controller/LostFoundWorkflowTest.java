package tn.esprit.campusfix.lostfound.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.campusfix.lostfound.JwtTestConfig;
import tn.esprit.campusfix.lostfound.repository.DeclarationRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Parcours HTTP complet avec un ADMIN, qui peut agir au nom des différents utilisateurs. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(JwtTestConfig.class)
class LostFoundWorkflowTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private DeclarationRepository declarations;

    @BeforeEach
    void setUp() {
        declarations.deleteAll();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer ADMIN")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static Integer id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private Integer declare(String type) throws Exception {
        return id(send(post("/api/declarations"), "{\"titre\":\"Sac\",\"categorie\":\"SAC\",\"typeDeclaration\":\""
                + type + "\",\"userId\":2}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE")));
    }

    private ResultActions claim(Integer declarationId, int userId) throws Exception {
        return send(post("/api/reclamations"), "{\"declarationId\":" + declarationId + ",\"userId\":" + userId + "}");
    }

    @Test
    @DisplayName("Créer, lire, filtrer, modifier, supprimer une déclaration")
    void crud() throws Exception {
        Integer id = declare("TROUVE");
        declare("PERDU");
        send(get("/api/declarations?type=TROUVE&categorie=SAC&statut=EN_ATTENTE"), "").andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1)).andExpect(jsonPath("$.content[0].id").value(id));
        send(put("/api/declarations/" + id), "{\"titre\":\"Sac rouge\",\"categorie\":\"SAC\",\"typeDeclaration\":\"TROUVE\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Sac rouge"))
                .andExpect(jsonPath("$.userId").value(2));
        send(delete("/api/declarations/" + id), "").andExpect(status().isNoContent());
        send(get("/api/declarations/" + id), "").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Réclamer puis restituer : doublon 409, autres rejetées, plus aucune réouverture")
    void claimAndReturn() throws Exception {
        Integer id = declare("TROUVE");
        Integer accepted = id(claim(id, 5).andExpect(status().isCreated()));
        Integer rejected = id(claim(id, 6).andExpect(status().isCreated()));
        claim(id, 5).andExpect(status().isConflict());
        claim(id, 2).andExpect(status().isBadRequest());
        claim(declare("PERDU"), 5).andExpect(status().isBadRequest());
        claim(999999, 5).andExpect(status().isNotFound());

        send(patch("/api/reclamations/" + accepted + "/statut"), "{\"statut\":\"ACCEPTEE\"}").andExpect(status().isOk());
        send(get("/api/reclamations/" + rejected), "").andExpect(jsonPath("$.statut").value("REJETEE"));
        send(get("/api/declarations/" + id + "/stats"), "").andExpect(jsonPath("$.estResolu").value(true))
                .andExpect(jsonPath("$.reclamationsAcceptees").value(1));

        claim(id, 7).andExpect(status().isBadRequest());
        send(patch("/api/declarations/" + id + "/statut"), "{\"statut\":\"EN_ATTENTE\"}").andExpect(status().isBadRequest());
        send(patch("/api/reclamations/" + rejected + "/statut"), "{\"statut\":\"EN_ATTENTE\"}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("La documentation OpenAPI expose l'authentification Bearer")
    void openApiDeclaresBearer() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }
}
