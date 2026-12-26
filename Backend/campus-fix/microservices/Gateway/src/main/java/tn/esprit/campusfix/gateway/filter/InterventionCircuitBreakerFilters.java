package tn.esprit.campusfix.gateway.filter;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.cloud.gateway.server.mvc.common.MvcUtils;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;

public final class InterventionCircuitBreakerFilters {

    private static final Set<String> FAILURE_STATUSES = Set.of("500", "502", "503", "504");

    private InterventionCircuitBreakerFilters() {
    }

    public static HandlerFilterFunction<ServerResponse, ServerResponse> interventionCircuitBreaker() {
        HandlerFilterFunction<ServerResponse, ServerResponse> circuit = circuitBreaker(config -> config
                .setId("interventionCB")
                .setFallbackUri("forward:/fallback/intervention")
                .setStatusCodes(FAILURE_STATUSES));

        return (request, next) -> {
            AtomicBoolean abandoned = new AtomicBoolean();
            AtomicReference<ClientHttpResponse> backendResponse = new AtomicReference<>();
            try {
                return circuit.filter(request, currentRequest -> {
                    ServerResponse response = next.handle(currentRequest);
                    backendResponse.set(MvcUtils.getAttribute(currentRequest, MvcUtils.CLIENT_RESPONSE_ATTR));
                    // Gateway MVC 5.1 ferme normalement la connexion lors de l'ecriture du corps.
                    // Le fallback remplace ce corps : fermer les 5xx rejetes et les reponses tardives.
                    if (FAILURE_STATUSES.contains(Integer.toString(response.statusCode().value()))
                            || abandoned.get()) {
                        closeResponse(backendResponse);
                    }
                    return response;
                });
            } finally {
                if (MvcUtils.getAttribute(request, MvcUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR) != null) {
                    abandoned.set(true);
                    closeResponse(backendResponse);
                }
            }
        };
    }

    private static void closeResponse(AtomicReference<ClientHttpResponse> responseReference) {
        ClientHttpResponse response = responseReference.getAndSet(null);
        if (response != null) {
            response.close();
        }
    }
}
