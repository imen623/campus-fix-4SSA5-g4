package tn.esprit.campusfix.lostfound;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Seul le decodeur est simule : "Bearer ADMIN" donne un jeton portant le role de realm ADMIN. */
@TestConfiguration
public class JwtTestConfig {

    private static final List<String> ROLES =
            List.of("ETUDIANT", "TECHNICIEN", "GESTIONNAIRE_OBJETS_TROUVES", "ADMIN");

    @Bean
    JwtDecoder jwtDecoder() {
        return token -> {
            if (!ROLES.contains(token)) {
                throw new BadJwtException("Jeton rejeté par le décodeur de test");
            }
            return Jwt.withTokenValue(token).header("typ", "JWT").subject("kc-" + token)
                    .issuedAt(Instant.now().minusSeconds(10)).expiresAt(Instant.now().plusSeconds(300))
                    .claim("realm_access", Map.of("roles", List.of(token))).build();
        };
    }
}
