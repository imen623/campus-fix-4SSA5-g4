package tn.esprit.campusfix.greencampus.config;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmRolesConverterTests {

    private final KeycloakRealmRolesConverter converter = new KeycloakRealmRolesConverter();

    @Test
    void preservesScopesAndAddsUniqueRealmRoles() {
        Jwt jwt = token().claim("scope", "openid profile")
                .claim("realm_access", Map.of("roles", List.of("ADMIN", "ADMIN", "RESPONSABLE_MAINTENANCE", " ", 42)))
                .build();

        assertThat(converter.convert(jwt)).extracting(GrantedAuthority::getAuthority)
                .containsExactly("SCOPE_openid", "SCOPE_profile", "ROLE_ADMIN", "ROLE_RESPONSABLE_MAINTENANCE");
    }

    @Test
    void malformedRealmClaimsDoNotGrantAnyRole() {
        for (Object realmAccess : List.of("ADMIN", Map.of("roles", "ADMIN"), Map.of("unknown", List.of("ADMIN")))) {
            assertThat(converter.convert(token().claim("realm_access", realmAccess).build())).isEmpty();
        }
        assertThat(converter.convert(token().build())).isEmpty();
    }

    private Jwt.Builder token() {
        return Jwt.withTokenValue("test-only").header("typ", "JWT").subject("test-user");
    }
}
