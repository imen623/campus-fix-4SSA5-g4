package tn.esprit.campusfix.roomresource.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Securite du microservice Room & Resource : validation JWT Keycloak et controle des roles par endpoint.
 * L'interrupteur room-resource.security.enabled (variable SECURITY_ENABLED) est actif par defaut.
 */
@Configuration
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "room-resource.security.enabled", havingValue = "true", matchIfMissing = true)
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        // Ressources : consultation pour tout utilisateur connecte, gestion reservee ADMIN / RESPONSABLE_MAINTENANCE
                        .requestMatchers(HttpMethod.GET, "/api/ressources", "/api/ressources/**").authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/api/ressources", "/api/ressources/**").authenticated()
                        .requestMatchers("/api/ressources", "/api/ressources/**")
                            .hasAnyRole("ADMIN", "RESPONSABLE_MAINTENANCE")
                        // Reservations : validation/refus reserves aux gestionnaires
                        .requestMatchers(HttpMethod.PATCH, "/api/reservations/*/statut")
                            .hasAnyRole("ADMIN", "RESPONSABLE_MAINTENANCE", "RESPONSABLE_EVENEMENT")
                        // Creation, consultation, annulation et disponibilite pour tout utilisateur authentifie
                        // (inclut les appels OpenFeign relayant le jeton depuis Event et GreenCampus)
                        .requestMatchers("/api/reservations", "/api/reservations/**").authenticated()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    /**
     * Chaine utilisee lorsque SECURITY_ENABLED=false (developpement local ou tests sans Keycloak).
     */
    @Bean
    @ConditionalOnProperty(name = "room-resource.security.enabled", havingValue = "false")
    SecurityFilterChain openSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .build();
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRolesConverter());
        return converter;
    }
}
