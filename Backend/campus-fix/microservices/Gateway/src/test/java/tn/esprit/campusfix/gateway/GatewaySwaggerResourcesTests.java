package tn.esprit.campusfix.gateway;

import jakarta.servlet.Filter;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
class GatewaySwaggerResourcesTests {

    @Autowired private WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter security;

    @Test
    void authenticatedPortalLoadsRealSwaggerAssetsAndUnifiedConfiguration() throws Exception {
        var authorities = List.of(new SimpleGrantedAuthority("OIDC_USER"));
        var token = OidcIdToken.withTokenValue("swagger-resource-test")
                .subject("documentation-user").issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300)).build();
        var user = new DefaultOidcUser(authorities, token);
        var authentication = new OAuth2AuthenticationToken(user, authorities, "keycloak");
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        var mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();

        mvc.perform(get("/swagger-ui.html").session(session))
                .andExpect(status().isOk()).andExpect(forwardedUrl("/gateway-docs/index.html"));
        mvc.perform(get("/gateway-docs/index.html").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("send-session-token")));
        mvc.perform(get("/gateway-docs/gateway-docs.js").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("requestInterceptor")));
        mvc.perform(get("/swagger-ui/swagger-ui.css").session(session)).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/swagger-ui-bundle.js").session(session)).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/swagger-ui-standalone-preset.js").session(session)).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urls.length()").value(8))
                .andExpect(jsonPath("$.urls[*].url", org.hamcrest.Matchers.hasItems(
                        "/user/v3/api-docs", "/intervention/v3/api-docs", "/greencampus/v3/api-docs")));
    }
}
