package tn.esprit.campusfix.greencampus.client;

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
import tn.esprit.campusfix.greencampus.exception.ApiException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CampusFeignConfigurationTests {

    private final RequestInterceptor interceptor = new CampusFeignConfiguration().campusBearerTokenRelay();

    @BeforeEach
    void prepareContext() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void relaysExactlyTheCurrentJwtWithoutDuplicatingIt() {
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication());
        RequestTemplate request = new RequestTemplate();

        interceptor.apply(request);
        interceptor.apply(request);

        assertThat(authorization(request)).containsExactly("Bearer current-user-test");
    }

    @Test
    void normalizesTheExistingCurrentBearerHeader() {
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication());
        RequestTemplate request = new RequestTemplate();
        request.header("authorization", "bearer current-user-test");

        interceptor.apply(request);

        assertThat(authorization(request)).containsExactly("Bearer current-user-test");
    }

    @Test
    void refusesMissingAuthenticationEvenWhenAnExplicitBearerIsProvided() {
        RequestTemplate request = new RequestTemplate();
        request.header(HttpHeaders.AUTHORIZATION, "Bearer explicit-test");

        assertRefused(request);
    }

    @Test
    void refusesAnonymousAndNonJwtCredentials() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "anonymous-test", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
        assertRefused(new RequestTemplate());
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "admin", "test-only", AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
        assertRefused(new RequestTemplate());
    }

    @Test
    void refusesAnUnauthenticatedJwt() {
        JwtAuthenticationToken authentication = jwtAuthentication();
        authentication.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertRefused(new RequestTemplate());
    }

    @Test
    void refusesForeignBasicAndMultipleAuthorizationHeaders() {
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication());
        for (List<String> headers : List.of(List.of("Bearer foreign-user-test"), List.of("Basic test-only"),
                List.of("Bearer current-user-test", "Bearer second-user-test"))) {
            RequestTemplate request = new RequestTemplate();
            request.header(HttpHeaders.AUTHORIZATION, headers);
            assertRefused(request);
        }
    }

    private void assertRefused(RequestTemplate request) {
        List<String> previousHeaders = authorization(request);
        assertThatThrownBy(() -> interceptor.apply(request))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
        assertThat(authorization(request)).isEqualTo(previousHeaders);
    }

    private JwtAuthenticationToken jwtAuthentication() {
        Jwt jwt = Jwt.withTokenValue("current-user-test").header("typ", "JWT").subject("test-admin").build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
    }

    private List<String> authorization(RequestTemplate request) {
        return request.headers().entrySet().stream()
                .filter(header -> HttpHeaders.AUTHORIZATION.equalsIgnoreCase(header.getKey()))
                .map(java.util.Map.Entry::getValue).flatMap(Collection::stream).toList();
    }
}
