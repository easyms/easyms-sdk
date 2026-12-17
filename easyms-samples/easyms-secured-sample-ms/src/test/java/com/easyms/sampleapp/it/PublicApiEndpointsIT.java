package com.easyms.sampleapp.it;

import com.easyms.it.probe.RealmRoleProbe;
import com.easyms.security.common.ms.config.security.RoutesHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * An application opening SOME of its API routes while the rest stays protected.
 *
 * <p>{@code RoutesHandler.publicEndpoints()} is the seam for that, and its default returns an empty
 * array — so the behaviour exists in the starter and nothing exercises it. An application that declares
 * a public route is also replacing {@code DefaultRoutesHandlerConfig}, which is conditional on the bean
 * being missing, so this test covers the override as well.
 *
 * <p>The pair of assertions is the point: a public route answering 200 proves nothing on its own, since
 * a chain that authenticates nobody would answer the same. The protected sibling, refused in the same
 * context, is what shows the opening is scoped.
 */
@SpringBootTest(properties = {
        "jwt.auth.converter.use-realm-roles=true",
        "jwt.auth.converter.resource-id=" + KeycloakSupport.CLIENT_ID,
})
@AutoConfigureMockMvc
@Import({RealmRoleProbe.class, PublicApiEndpointsIT.OpenOneRoute.class})
class PublicApiEndpointsIT {

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void resourceServer(DynamicPropertyRegistry registry) {
        KeycloakSupport.registerResourceServer(registry);
    }

    @TestConfiguration
    static class OpenOneRoute {
        @Bean
        RoutesHandler routesHandler() {
            return new RoutesHandler() {
                @Override
                public RequestMatcher[] publicEndpoints() {
                    return new RequestMatcher[]{PathPatternRequestMatcher.pathPattern("/it/authorities")};
                }
            };
        }
    }

    @Test
    void a_route_declared_public_answers_without_any_token() throws Exception {
        mockMvc.perform(get("/it/authorities")).andExpect(status().isOk());
    }

    @Test
    void a_route_that_was_not_declared_public_is_still_refused() throws Exception {
        mockMvc.perform(get("/it/realm-admin")).andExpect(status().isForbidden());
    }

    @Test
    void the_applications_own_api_is_still_refused() throws Exception {
        mockMvc.perform(get("/api/v1/clients/{id}", "1")).andExpect(status().isForbidden());
    }

    @Test
    void a_real_token_still_reaches_the_protected_route() throws Exception {
        // Opening one route must not disturb the rest of the chain: the resource server still runs, and
        // a genuine realm role still opens what it guards.
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-public-admin", KeycloakSupport.ROLE_ADMIN);

        mockMvc.perform(get("/it/realm-admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
