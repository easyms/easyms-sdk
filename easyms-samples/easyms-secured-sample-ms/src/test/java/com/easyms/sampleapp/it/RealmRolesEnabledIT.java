package com.easyms.sampleapp.it;

import com.easyms.it.probe.RealmRoleProbe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The secured sample, driven by tokens a REAL Keycloak minted, with realm roles mapped.
 *
 * <p>This is the shape that broke in production and that no unit test could catch: the issuer is
 * validated, the signing keys are fetched over HTTP from the server that signed, and the claims are the
 * ones Keycloak actually emits — not a locally forged token read by a stub decoder.
 *
 * <p>Note what the imported realm says: its users hold REALM roles and no client role. Before realm
 * roles were mapped, a genuine token from this very realm produced no authority at all, so the sample
 * could not work against the Keycloak its own docker-compose starts. {@link RealmRolesDisabledIT}
 * pins that former behaviour.
 */
@SpringBootTest(properties = {
        "jwt.auth.converter.use-realm-roles=true",
        "jwt.auth.converter.resource-id=" + KeycloakSupport.CLIENT_ID,
})
@AutoConfigureMockMvc
@Import(RealmRoleProbe.class)
class RealmRolesEnabledIT {

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void resourceServer(DynamicPropertyRegistry registry) {
        KeycloakSupport.registerResourceServer(registry);
    }

    @Test
    void realm_roles_of_a_real_token_become_authorities() throws Exception {
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-realm-admin", KeycloakSupport.ROLE_ADMIN);

        mockMvc.perform(get("/it/authorities").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(KeycloakSupport.ROLE_ADMIN)));
    }

    @Test
    void a_route_guarded_by_a_realm_role_is_reachable_with_that_role() throws Exception {
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-realm-admin-2", KeycloakSupport.ROLE_ADMIN);

        mockMvc.perform(get("/it/realm-admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void the_same_route_is_refused_to_a_user_holding_another_realm_role() throws Exception {
        String token = KeycloakSupport.tokenForUserWithRealmRoles(
                "it-realm-user", KeycloakSupport.ROLE_USER);

        mockMvc.perform(get("/it/realm-admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void a_call_without_a_token_is_refused() throws Exception {
        mockMvc.perform(get("/it/realm-admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    void a_forged_token_is_refused_because_the_signature_is_checked_against_the_server() throws Exception {
        // The positive control of this suite: if this passed, the three assertions above would prove
        // nothing about a real Keycloak — they would hold for any string.
        mockMvc.perform(get("/it/realm-admin").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }
}
