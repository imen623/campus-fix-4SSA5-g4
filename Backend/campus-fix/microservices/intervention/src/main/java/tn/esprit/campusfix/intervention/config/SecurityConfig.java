package tn.esprit.campusfix.intervention.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/interventions/mes-rappels").hasRole("TECHNICIEN")
                        .requestMatchers(HttpMethod.HEAD, "/api/interventions/mes-rappels").hasRole("TECHNICIEN")
                        .requestMatchers(HttpMethod.GET, "/api/**")
                            .hasAnyRole("TECHNICIEN", "RESPONSABLE_MAINTENANCE", "ADMIN")
                        .requestMatchers(HttpMethod.HEAD, "/api/**")
                            .hasAnyRole("TECHNICIEN", "RESPONSABLE_MAINTENANCE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/interventions", "/api/inspections/**",
                                "/api/rapports/**", "/api/elements-inspection/**")
                            .hasAnyRole("TECHNICIEN", "RESPONSABLE_MAINTENANCE", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/interventions/*", "/api/inspections/**", "/api/rapports/**",
                                "/api/elements-inspection/**")
                            .hasAnyRole("TECHNICIEN", "RESPONSABLE_MAINTENANCE", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/interventions/*/prise-en-charge").hasRole("TECHNICIEN")
                        .requestMatchers(HttpMethod.PATCH, "/api/interventions/*/status")
                            .hasAnyRole("TECHNICIEN", "RESPONSABLE_MAINTENANCE", "ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("RESPONSABLE_MAINTENANCE", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRolesConverter());
        return converter;
    }
}
