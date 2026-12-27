package tn.esprit.campusfix.intervention.client;

import feign.RequestInterceptor;
import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

// Chargee uniquement par le contexte Feign de UserClient, sans configuration globale.
public class UserFeignConfiguration {

    @Bean
    public RequestInterceptor userBearerTokenRelay() {
        return template -> {
            List<String> explicitHeaders = template.headers().entrySet().stream()
                    .filter(entry -> HttpHeaders.AUTHORIZATION.equalsIgnoreCase(entry.getKey()))
                    .map(java.util.Map.Entry::getValue)
                    .flatMap(Collection::stream)
                    .filter(value -> value != null && !value.isBlank())
                    .toList();
            if (!explicitHeaders.isEmpty()) {
                if (explicitHeaders.size() != 1 || !isBearer(explicitHeaders.get(0))) {
                    throw serviceAccountRequired();
                }
                // retrieveIdentity fournit deja le jeton valide du technicien connecte.
                return;
            }

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof JwtAuthenticationToken jwt && jwt.isAuthenticated()) {
                template.removeHeader(HttpHeaders.AUTHORIZATION);
                template.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getToken().getTokenValue());
                return;
            }
            throw serviceAccountRequired();
        };
    }

    private static boolean isBearer(String value) {
        return value.regionMatches(true, 0, "Bearer ", 0, 7) && !value.substring(7).isBlank();
    }

    private static ResponseStatusException serviceAccountRequired() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Compte de service requis pour un appel User sans utilisateur connecté");
    }
}
