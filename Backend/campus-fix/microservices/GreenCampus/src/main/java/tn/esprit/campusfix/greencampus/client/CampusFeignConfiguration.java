package tn.esprit.campusfix.greencampus.client;

import feign.RequestInterceptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.campusfix.greencampus.exception.ApiException;

// Scoped to EventClient and RoomResourceClient; never registered as a global Feign interceptor.
public class CampusFeignConfiguration {

    @Bean
    public RequestInterceptor campusBearerTokenRelay() {
        return template -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (!(authentication instanceof JwtAuthenticationToken jwt) || !jwt.isAuthenticated()
                    || jwt.getToken().getTokenValue().isBlank()) {
                throw authenticationRequired();
            }

            String currentToken = jwt.getToken().getTokenValue();
            List<String> authorizationNames = new ArrayList<>();
            List<String> authorizationValues = new ArrayList<>();
            for (Map.Entry<String, java.util.Collection<String>> header : template.headers().entrySet()) {
                if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(header.getKey())) {
                    authorizationNames.add(header.getKey());
                    authorizationValues.addAll(header.getValue());
                }
            }
            if (!authorizationNames.isEmpty() && (authorizationValues.size() != 1
                    || !isCurrentBearer(authorizationValues.get(0), currentToken))) {
                throw authenticationRequired();
            }

            authorizationNames.forEach(template::removeHeader);
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + currentToken);
        };
    }

    private static boolean isCurrentBearer(String value, String currentToken) {
        return value != null && value.regionMatches(true, 0, "Bearer ", 0, 7)
                && value.substring(7).equals(currentToken);
    }

    private static ApiException authenticationRequired() {
        return new ApiException(HttpStatus.BAD_GATEWAY,
                "Un jeton utilisateur unique est requis pour consulter les services du campus");
    }
}
