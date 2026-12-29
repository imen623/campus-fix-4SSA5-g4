package tn.esprit.campusfix.gateway.control;

import java.time.Instant;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Hidden
@Controller
public class GatewayDocumentationController {

    private final OAuth2AuthorizedClientManager clientManager;

    public GatewayDocumentationController(OAuth2AuthorizedClientManager clientManager) {
        this.clientManager = clientManager;
    }

    @GetMapping({"/", "/swagger-ui.html"})
    public String documentation() {
        return "forward:/gateway-docs/index.html";
    }

    @GetMapping("/gateway-docs/session")
    @ResponseBody
    public ResponseEntity<DocumentationSession> session(Authentication authentication,
            CsrfToken csrfToken, HttpServletRequest request, HttpServletResponse response) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauth)
                || !"keycloak".equals(oauth.getAuthorizedClientRegistrationId())) {
            return unavailableSession();
        }
        OAuth2AuthorizedClient client;
        try {
            client = clientManager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("keycloak")
                    .principal(authentication)
                    .attribute(HttpServletRequest.class.getName(), request)
                    .attribute(HttpServletResponse.class.getName(), response)
                    .build());
        } catch (OAuth2AuthorizationException exception) {
            return unavailableSession();
        }
        if (client == null || client.getAccessToken() == null
                || (client.getAccessToken().getExpiresAt() != null
                    && !client.getAccessToken().getExpiresAt().isAfter(Instant.now()))) {
            return unavailableSession();
        }
        String username = oauth.getPrincipal().getAttribute("preferred_username");
        if (username == null || username.isBlank()) {
            username = authentication.getName();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(new DocumentationSession(username, client.getAccessToken().getTokenValue(),
                        csrfToken.getHeaderName(), csrfToken.getParameterName(), csrfToken.getToken()));
    }

    private ResponseEntity<DocumentationSession> unavailableSession() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .build();
    }

    public record DocumentationSession(String username, String accessToken,
            String csrfHeaderName, String csrfParameterName, String csrfToken) {
    }
}
