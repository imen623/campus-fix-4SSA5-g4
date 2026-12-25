package tn.esprit.campusfix.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.rewritePath;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.stripPrefix;
import static tn.esprit.campusfix.gateway.filter.InterventionCircuitBreakerFilters.interventionCircuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

@EnableDiscoveryClient
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {

        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public RouterFunction<ServerResponse> gatewayRoutes() {
        return route("INTERVENTION")
                .route(path("/intervention/**"), http())
                .before(stripPrefix(1))
                // Le circuit enveloppe aussi le load balancer : aucune instance Eureka => repli.
                .filter(interventionCircuitBreaker())
                .filter(lb("intervention"))
                .build()
                .and(route("GREENCAMPUS")
                        .route(path("/greencampus/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("greencampus"))
                        .build())
                .and(route("USER")
                        .route(path("/user/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("user"))
                        .build())
                .and(route("LOST-FOUND-API")
                        .route(path("/api/lost-found/**"), http())
                        .before(rewritePath("/api/lost-found/?(.*)", "/api/$1"))
                        .filter(lb("lost-found"))
                        .build())
                .and(route("LOST-FOUND")
                        .route(path("/lost-found/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("lost-found"))
                        .build())
                .and(route("EVENT")
                        .route(path("/event/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("event"))
                        .build())
                .and(route("TRAINING-WORKSHOP")
                        .route(path("/training-workshop/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("training-workshop"))
                        .build())
                .and(route("ROOM-RESOURCE")
                        .route(path("/room-resource/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("room-resource"))
                        .build())
                .and(route("MAINTENANCE")
                        .route(path("/maintenance/**"), http())
                        .before(stripPrefix(1))
                        .filter(lb("maintenance-service"))
                        .build());
    }

}
