package tn.esprit.campusfix.event.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Relaie vers room-resource le jeton Bearer de la requête entrante, s'il existe.
 * Sans jeton, l'appel part sans en-tête Authorization (room-resource n'en exige pas aujourd'hui).
 *
 * Volontairement sans @Configuration : chargée uniquement par le contexte Feign de RoomResourceClient.
 */
public class RoomResourceFeignConfiguration {

    @Bean
    public RequestInterceptor roomResourceBearerTokenRelay() {
        return template -> {
            if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                return;
            }
            String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
            if (isBearer(authorization)) {
                template.removeHeader(HttpHeaders.AUTHORIZATION);
                template.header(HttpHeaders.AUTHORIZATION, authorization);
            }
        };
    }

    private static boolean isBearer(String value) {
        return value != null && value.regionMatches(true, 0, "Bearer ", 0, 7) && !value.substring(7).isBlank();
    }
}
