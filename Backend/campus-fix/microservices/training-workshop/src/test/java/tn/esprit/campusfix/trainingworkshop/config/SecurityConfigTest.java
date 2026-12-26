package tn.esprit.campusfix.trainingworkshop.config;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.campusfix.trainingworkshop.control.FormationRestController;
import tn.esprit.campusfix.trainingworkshop.service.IFormationService;

@WebMvcTest(controllers = FormationRestController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "training.security.enabled=true")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IFormationService formationService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void whenSecurityEnabled_unauthenticatedRequestReturns401_andJwtSucceeds() throws Exception {
        mockMvc.perform(get("/api/formations"))
                .andExpect(status().isUnauthorized());

        when(formationService.getFormations(
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/formations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))))
                .andExpect(status().isOk());
    }

    @Test
    void realmRoleConverter_extractsKeycloakRoles() {
        SecurityConfig.KeycloakRealmRoleConverter converter = new SecurityConfig.KeycloakRealmRoleConverter();
        Jwt jwt = new Jwt(
                "token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "RS256"),
                Map.of("sub", "user-1", "realm_access", Map.of("roles", List.of("etudiant", "formateur")))
        );

        var authorities = converter.convert(jwt);

        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_ETUDIANT")));
        assertTrue(authorities.contains(new SimpleGrantedAuthority("ROLE_FORMATEUR")));
    }
}
