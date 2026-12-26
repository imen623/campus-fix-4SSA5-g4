package tn.esprit.campusfix.intervention;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.intervention.client.UserFeignConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserFeignConfigurationTests {

    private final RequestInterceptor interceptor = new UserFeignConfiguration().userBearerTokenRelay();

    @BeforeEach
    void prepareAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void forwardsCurrentJwtToUser() {
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication());
        RequestTemplate request = new RequestTemplate();

        interceptor.apply(request);

        assertThat(authorization(request)).containsExactly("Bearer current-user-test-token");
    }

    @Test
    void preservesExplicitBearerWithoutAddingCurrentToken() {
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication());
        RequestTemplate request = new RequestTemplate();
        request.header(HttpHeaders.AUTHORIZATION, "Bearer explicit-identity-test-token");

        interceptor.apply(request);
        interceptor.apply(request);

        assertThat(authorization(request)).containsExactly("Bearer explicit-identity-test-token");
    }

    @Test
    void acceptsExplicitBearerWhenIdentityCallProvidesItsToken() {
        RequestTemplate request = new RequestTemplate();
        request.header("authorization", "Bearer explicit-identity-test-token");

        interceptor.apply(request);

        assertThat(authorization(request)).containsExactly("Bearer explicit-identity-test-token");
    }

    @Test
    void refusesUserCallWithoutAuthentication() {
        assertServiceAccountRequired(new RequestTemplate());
    }

    @Test
    void refusesAnonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "anonymous-test", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertServiceAccountRequired(new RequestTemplate());
    }

    @Test
    void refusesAuthenticatedNonBearerCredentials() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "technicien", "test-only", AuthorityUtils.createAuthorityList("ROLE_TECHNICIEN")));

        assertServiceAccountRequired(new RequestTemplate());
    }

    @Test
    void refusesJwtThatWasNotAuthenticated() {
        JwtAuthenticationToken authentication = jwtAuthentication();
        authentication.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertServiceAccountRequired(new RequestTemplate());
    }

    @Test
    void refusesNonBearerExplicitAuthorization() {
        RequestTemplate request = new RequestTemplate();
        request.header(HttpHeaders.AUTHORIZATION, "Basic test-only");

        assertServiceAccountRequired(request);
    }

    private void assertServiceAccountRequired(RequestTemplate request) {
        List<String> before = authorization(request);
        assertThatThrownBy(() -> interceptor.apply(request))
                .isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(exception.getReason()).contains("Compte de service requis");
                });
        assertThat(authorization(request)).isEqualTo(before);
    }

    private JwtAuthenticationToken jwtAuthentication() {
        Jwt jwt = Jwt.withTokenValue("current-user-test-token")
                .header("typ", "JWT").subject("keycloak-technicien-test").build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList("ROLE_TECHNICIEN"));
    }

    private List<String> authorization(RequestTemplate request) {
        return request.headers().entrySet().stream()
                .filter(entry -> HttpHeaders.AUTHORIZATION.equalsIgnoreCase(entry.getKey()))
                .map(java.util.Map.Entry::getValue)
                .flatMap(Collection::stream)
                .toList();
    }
}
