package com.easyms.test;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TestJWTUtilsTest {

    @Test
    void should_put_roles_on_the_default_client_when_only_roles_are_given() {
        Jwt jwt = TestJWTUtils.decode(TestJWTUtils.encode("admin", "user"));

        assertThat(clientRoles(jwt, TestJWTUtils.DEFAULT_CLIENT_ID)).containsExactly("admin", "user");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(TestJWTUtils.DEFAULT_ISSUER);
        assertThat(jwt.hasClaim("realm_access")).isFalse();
    }

    @Test
    void should_put_roles_on_the_requested_client() {
        Jwt jwt = TestJWTUtils.decode(TestJWTUtils.encodeClientRoles("another-client", "admin"));

        assertThat(clientRoles(jwt, "another-client")).containsExactly("admin");
    }

    @Test
    void should_emit_realm_roles_without_any_resource_access() {
        Jwt jwt = TestJWTUtils.decode(TestJWTUtils.encodeRealmRoles("PLATFORM_OWNER"));

        assertThat(realmRoles(jwt)).containsExactly("PLATFORM_OWNER");
        assertThat(jwt.hasClaim("resource_access")).isFalse();
    }

    @Test
    void should_emit_both_role_kinds_for_a_chosen_issuer() {
        Jwt jwt = TestJWTUtils.decode(TestJWTUtils.encode(
                "https://idp.example.org/realms/tenant", "tenant-api",
                List.of("admin"), List.of("ADMIN_CLIENT")));

        assertThat(jwt.getClaimAsString("iss")).isEqualTo("https://idp.example.org/realms/tenant");
        assertThat(clientRoles(jwt, "tenant-api")).containsExactly("admin");
        assertThat(realmRoles(jwt)).containsExactly("ADMIN_CLIENT");
    }

    @SuppressWarnings("unchecked")
    private List<String> clientRoles(Jwt jwt, String clientId) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        return (List<String>) ((Map<String, Object>) resourceAccess.get(clientId)).get("roles");
    }

    @SuppressWarnings("unchecked")
    private List<String> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        return (List<String>) realmAccess.get("roles");
    }
}
