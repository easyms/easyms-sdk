package com.easyms.sampleapp.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * What the three security chains of the starters actually answer, against a real Keycloak.
 *
 * <p>The assertions are READ FROM THE CODE, not assumed:
 *
 * <ul>
 *   <li>{@code ActuatorSecurityConfig} matches every actuator endpoint at {@code @Order(1)}, permits
 *       health and info, and demands {@code ROLE_ACTUATOR} over HTTP Basic for the rest, with a
 *       {@code BasicAuthenticationEntryPoint} whose realm is {@code actuator} — so an anonymous call
 *       to another endpoint answers 401 and names that realm.</li>
 *   <li>{@code PublicEndpointsWebSecurityConfig} matches the technical routes {@code RoutesHandler}
 *       lists — Swagger, the API docs, the H2 console, {@code /error} — and permits all of them.</li>
 *   <li>{@code WebSecurityConfiguration} matches everything else, requires authentication, and refuses
 *       with the configurable entry point, a 403 by default.</li>
 * </ul>
 *
 * <p>The credentials and the exposure are set here rather than taken from the application's own
 * configuration: a test that reads the value it asserts proves only that it can read.
 */
@SpringBootTest(properties = {
        "easyms.security.actuator.user=it-actuator",
        "easyms.security.actuator.password=it-actuator-password",
        // `env` is not exposed by default, and an endpoint that is not exposed answers 404 — which would
        // look like "the chain let it through" instead of "it does not exist".
        "management.endpoints.web.exposure.include=health,info,env",
        "jwt.auth.converter.use-realm-roles=true",
        "jwt.auth.converter.resource-id=" + KeycloakSupport.CLIENT_ID,
})
@AutoConfigureMockMvc
class SecurityChainsIT {

    private static final String ACTUATOR_BASIC = basic("it-actuator", "it-actuator-password");

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void resourceServer(DynamicPropertyRegistry registry) {
        KeycloakSupport.registerResourceServer(registry);
    }

    // ── actuator chain ───────────────────────────────────────────────────────────────────────────

    @Test
    void health_is_open_to_anyone() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void info_is_open_to_anyone() throws Exception {
        mockMvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void another_actuator_endpoint_is_refused_to_anyone_anonymous_and_names_its_realm() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.containsString("actuator")));
    }

    @Test
    void another_actuator_endpoint_opens_to_the_actuator_credentials() throws Exception {
        mockMvc.perform(get("/actuator/env").header("Authorization", ACTUATOR_BASIC))
                .andExpect(status().isOk());
    }

    @Test
    void the_actuator_refuses_a_wrong_password() throws Exception {
        mockMvc.perform(get("/actuator/env")
                        .header("Authorization", basic("it-actuator", "not-the-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void a_bearer_token_does_not_open_the_actuator() throws Exception {
        // The actuator chain is Basic only: a JWT that opens the API is not a credential here. Worth
        // pinning, because an operator holding an admin token naturally expects it to work.
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-chains-admin", KeycloakSupport.ROLE_ADMIN);

        mockMvc.perform(get("/actuator/env").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ── public / technical chain ─────────────────────────────────────────────────────────────────

    @Test
    void the_api_documentation_is_open_to_anyone() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    // ── API chain ────────────────────────────────────────────────────────────────────────────────

    @Test
    void an_api_call_without_a_token_is_refused_with_the_default_entry_point() throws Exception {
        mockMvc.perform(get("/api/v1/clients/{id}", "1")).andExpect(status().isForbidden());
    }

    @Test
    void an_api_call_with_an_unreadable_token_is_refused_as_unauthenticated() throws Exception {
        // Not the same answer as no token at all: the resource server answers its own 401 when a token
        // is present and invalid, while a missing credential goes through the chain's entry point.
        mockMvc.perform(get("/api/v1/clients/{id}", "1").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void an_api_call_with_a_real_token_lacking_the_authority_is_refused() throws Exception {
        // The sample guards this route with the CLIENT role `admin`; this user holds a REALM role, so it
        // authenticates and is then refused on authorization — a 403 that follows a successful
        // authentication, which is the distinction the API chain exists to make.
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-chains-user", KeycloakSupport.ROLE_USER);

        mockMvc.perform(get("/api/v1/clients/{id}", "1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private static String basic(String user, String password) {
        return "Basic " + java.util.Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
