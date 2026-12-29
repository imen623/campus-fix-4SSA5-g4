package tn.esprit.campusfix.event.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests du relais du jeton Bearer vers room-resource.
 */
class RoomResourceFeignConfigurationTest {

    private final RequestInterceptor interceptor =
            new RoomResourceFeignConfiguration().roomResourceBearerTokenRelay();

    @AfterEach
    void nettoyer() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("Le jeton Bearer entrant est relayé")
    void relaieLeJeton() {
        requeteEntrante("Bearer jeton-de-test");
        assertThat(appliquer().headers().get(HttpHeaders.AUTHORIZATION)).containsExactly("Bearer jeton-de-test");
    }

    @Test
    @DisplayName("Sans jeton, l'appel part sans en-tête Authorization")
    void sansJeton() {
        requeteEntrante(null);
        assertThat(appliquer().headers()).doesNotContainKey(HttpHeaders.AUTHORIZATION);
    }

    @Test
    @DisplayName("Un en-tête non Bearer n'est pas relayé")
    void nonBearer() {
        requeteEntrante("Basic test");
        assertThat(appliquer().headers()).doesNotContainKey(HttpHeaders.AUTHORIZATION);
    }

    @Test
    @DisplayName("Hors requête HTTP, l'appel n'échoue pas")
    void horsRequeteHttp() {
        assertThat(appliquer().headers()).doesNotContainKey(HttpHeaders.AUTHORIZATION);
    }

    private RequestTemplate appliquer() {
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);
        return template;
    }

    private static void requeteEntrante(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorization != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
