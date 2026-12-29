package tn.esprit.campusfix.event.config;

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
 * Sécurité du microservice Event : jetons JWT Keycloak et rôles par endpoint.
 * L'interrupteur event.security.enabled (variable SECURITY_ENABLED) est actif par défaut.
 */
@Configuration
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "event.security.enabled", havingValue = "true", matchIfMissing = true)
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // L'ordre compte : la première règle qui correspond est appliquée.
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        // Inscriptions : lecture pour tout utilisateur connecté, écriture pour les étudiants
                        .requestMatchers(HttpMethod.GET, "/api/events/*/registrations", "/api/events/users/**")
                            .authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/api/events/*/registrations", "/api/events/users/**")
                            .authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/events/*/registrations")
                            .hasAnyRole("ETUDIANT", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/events/*/registrations/*")
                            .hasAnyRole("ETUDIANT", "ADMIN")
                        // Lecture publique : training-workshop appelle ces deux endpoints sans jeton.
                        // "*" ne couvre qu'un seul segment, donc pas /api/events/{id}/registrations.
                        .requestMatchers(HttpMethod.GET, "/api/events", "/api/events/*").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/api/events", "/api/events/*").permitAll()
                        // Tout le reste (POST, PUT, DELETE, PATCH publish et cancel)
                        .requestMatchers("/api/events", "/api/events/**")
                            .hasAnyRole("RESPONSABLE_EVENEMENT", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    /**
     * Chaîne utilisée quand SECURITY_ENABLED=false : aucun contrôle, comportement d'avant la sécurité.
     */
    @Bean
    @ConditionalOnProperty(name = "event.security.enabled", havingValue = "false")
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
