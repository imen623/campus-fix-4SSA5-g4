package tn.esprit.campusfix.gateway.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain documentationSecurityFilterChain(
            HttpSecurity http, ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientRepository authorizedClients,
            @Value("${gateway.security.post-logout-redirect-uri:http://localhost:8089/swagger-ui.html}")
            String postLogoutRedirectUri) throws Exception {
        AuthenticationEntryPoint documentationEntryPoint = DelegatingAuthenticationEntryPoint.builder()
                .addEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/gateway-docs/session"))
                .defaultEntryPoint(new LoginUrlAuthenticationEntryPoint("/oauth2/authorization/keycloak"))
                .build();
        OidcClientInitiatedLogoutSuccessHandler logout =
                new OidcClientInitiatedLogoutSuccessHandler(registrations);
        logout.setPostLogoutRedirectUri(postLogoutRedirectUri);
        logout.setDefaultTargetUrl(postLogoutRedirectUri);

        return http
                .securityMatcher("/", "/swagger-ui.html", "/swagger-ui-native.html", "/swagger-ui/**",
                        "/v3/api-docs", "/v3/api-docs/**", "/gateway-docs/**",
                        "/oauth2/**", "/login/**", "/logout",
                        "/user/v3/api-docs", "/user/v3/api-docs/**",
                        "/intervention/v3/api-docs", "/intervention/v3/api-docs/**",
                        "/greencampus/v3/api-docs", "/greencampus/v3/api-docs/**",
                        "/lost-found/v3/api-docs", "/lost-found/v3/api-docs/**",
                        "/event/v3/api-docs", "/event/v3/api-docs/**",
                        "/training-workshop/v3/api-docs", "/training-workshop/v3/api-docs/**",
                        "/room-resource/v3/api-docs", "/room-resource/v3/api-docs/**",
                        "/maintenance/v3/api-docs", "/maintenance/v3/api-docs/**")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/oauth2/**", "/login/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(documentationEntryPoint))
                .oauth2Login(login -> login
                        .authorizedClientRepository(authorizedClients)
                        .loginPage("/oauth2/authorization/keycloak")
                        .defaultSuccessUrl("/swagger-ui.html", true))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                // Keep CSRF enabled for this session and the standard POST /logout.
                .logout(configurer -> configurer.logoutSuccessHandler(logout)
                        .invalidateHttpSession(true).clearAuthentication(true).deleteCookies("CAMPUSFIX_GATEWAY_SESSION"))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .requestCache(cache -> cache.disable())
                .authorizeHttpRequests(authorize -> authorize
                        // The internal circuit-breaker fallback preserves FORWARD/ERROR dispatches.
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/intervention/api/**")
                            .hasAnyRole("ADMIN", "RESPONSABLE_MAINTENANCE", "TECHNICIEN")
                        .requestMatchers("/greencampus/api/**")
                            .hasAnyRole("ADMIN", "RESPONSABLE_MAINTENANCE")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRolesConverter());
        return converter;
    }
}
