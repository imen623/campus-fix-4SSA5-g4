package tn.esprit.campusfix.lostfound.controller;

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
import tn.esprit.campusfix.lostfound.JwtTestConfig;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(JwtTestConfig.class)
class ErrorHandlingTest {

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "{bad",
            "{\"titre\":\"x\",\"categorie\":\"ZZZ\",\"typeDeclaration\":\"PERDU\",\"userId\":1}",
            "{\"titre\":\"\"}"
    })
    @DisplayName("Corps invalide → 400")
    void invalidBody(String body) throws Exception {
        mvc.perform(post("/api/declarations").header("Authorization", "Bearer ETUDIANT").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/declarations/abc", "/api/declarations?type=ZZZ", "/api/declarations?sort=foo"})
    @DisplayName("Identifiant, filtre ou tri invalide → 400")
    void invalidParameters(String url) throws Exception {
        mvc.perform(get(url).header("Authorization", "Bearer ETUDIANT")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Route inconnue → 404, méthode non supportée → 405, type de contenu → 415")
    void springWebErrorsKeepTheirStatus() throws Exception {
        mvc.perform(get("/api/nexistepas").header("Authorization", "Bearer ETUDIANT")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/declarations").header("Authorization", "Bearer ETUDIANT")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
        mvc.perform(post("/api/declarations").header("Authorization", "Bearer ETUDIANT").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
