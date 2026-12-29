package tn.esprit.campusfix.gateway;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import tn.esprit.campusfix.gateway.control.GatewayDocumentationController;
import tn.esprit.campusfix.gateway.control.GatewayDocumentationController.DocumentationSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GatewayDocumentationControllerTests {

    private OAuth2AuthorizedClientManager manager;
    private GatewayDocumentationController controller;
    private OAuth2AuthenticationToken authentication;
    private ClientRegistration registration;
    private final DefaultCsrfToken csrf = new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "test-csrf");

    @BeforeEach
    void setup() {
        manager = mock(OAuth2AuthorizedClientManager.class);
        controller = new GatewayDocumentationController(manager);
        var authorities = List.of(new SimpleGrantedAuthority("OIDC_USER"));
        var principal = new DefaultOAuth2User(authorities,
                Map.of("sub", "documentation-user", "preferred_username", "ahmed"), "sub");
        authentication = new OAuth2AuthenticationToken(principal, authorities, "keycloak");
        registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId("campusfix-gateway").clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationUri("http://localhost:8180/realms/campus-fix/protocol/openid-connect/auth")
                .tokenUri("http://localhost:8180/realms/campus-fix/protocol/openid-connect/token")
                .redirectUri("{baseUrl}/login/oauth2/code/keycloak").build();
    }

    @Test
    void portalUsesTheProtectedStaticPage() {
        assertThat(controller.documentation()).isEqualTo("forward:/gateway-docs/index.html");
    }

    @Test
    void documentationSessionReturnsTheCurrentTokenWithoutCaching() {
        when(manager.authorize(any(OAuth2AuthorizeRequest.class))).thenReturn(client(Instant.now().plusSeconds(300)));
        ResponseEntity<DocumentationSession> response = callSession();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().username()).isEqualTo("ahmed");
        assertThat(response.getBody().accessToken()).isEqualTo("documentation-test-token");
        assertThat(response.getBody().csrfParameterName()).isEqualTo("_csrf");
        assertThat(response.getBody().csrfToken()).isEqualTo("test-csrf");
    }

    @Test
    void aPlainAuthenticationCannotExposeAnOAuthToken() {
        var response = controller.session(
                new UsernamePasswordAuthenticationToken("user", null, List.of()),
                csrf, new MockHttpServletRequest(), new MockHttpServletResponse());

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).isNull();
        verifyNoInteractions(manager);
    }

    @Test
    void missingAuthorizedClientRequiresLoginAgain() {
        assertThat(callSession().getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void expiredAuthorizedClientIsNotReturnedToTheBrowser() {
        when(manager.authorize(any(OAuth2AuthorizeRequest.class))).thenReturn(client(Instant.now().minusSeconds(1)));
        var response = callSession();
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).isNull();
    }

    @Test
    void aRevokedRefreshTokenRequiresLoginAgain() {
        when(manager.authorize(any(OAuth2AuthorizeRequest.class)))
                .thenThrow(new OAuth2AuthorizationException(new OAuth2Error("invalid_grant")));

        var response = callSession();
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).isNull();
    }

    private OAuth2AuthorizedClient client(Instant expiry) {
        return new OAuth2AuthorizedClient(registration, authentication.getName(),
                new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "documentation-test-token",
                        expiry.minusSeconds(300), expiry));
    }

    private ResponseEntity<DocumentationSession> callSession() {
        return controller.session(authentication, csrf, new MockHttpServletRequest(), new MockHttpServletResponse());
    }
}
