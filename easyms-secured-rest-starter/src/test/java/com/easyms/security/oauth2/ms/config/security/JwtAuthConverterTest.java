package com.easyms.security.oauth2.ms.config.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private static final String RESOURCE_ID = "my-client";

    private JwtAuthConverterProperties properties;

    @BeforeEach
    void setUp() {
        properties = new JwtAuthConverterProperties();
        properties.setResourceId(RESOURCE_ID);
        properties.setPrincipalAttribute("preferred_username");
    }

    @Test
    void should_map_client_roles_when_realm_roles_are_disabled() {
        Jwt jwt = jwt(clientRoles("admin", "user"), realmRoles("PLATFORM_OWNER"));

        assertThat(authorities(jwt)).containsExactlyInAnyOrder("admin", "user");
    }

    @Test
    void should_map_realm_roles_too_when_enabled() {
        properties.setUseRealmRoles(true);
        Jwt jwt = jwt(clientRoles("admin"), realmRoles("PLATFORM_OWNER", "ADMIN_CLIENT"));

        assertThat(authorities(jwt)).containsExactlyInAnyOrder("admin", "PLATFORM_OWNER", "ADMIN_CLIENT");
    }

    @Test
    void should_map_realm_roles_when_token_has_no_resource_access() {
        properties.setUseRealmRoles(true);
        Jwt jwt = jwt(null, realmRoles("ADMIN_CLIENT"));

        assertThat(authorities(jwt)).containsExactly("ADMIN_CLIENT");
    }

    @Test
    void should_not_fail_when_token_carries_no_role_claim_at_all() {
        properties.setUseRealmRoles(true);
        Jwt jwt = jwt(null, null);

        assertThat(authorities(jwt)).isEmpty();
    }

    @Test
    void should_ignore_roles_of_another_client() {
        Jwt jwt = jwt(Map.of("another-client", Map.of("roles", List.of("admin"))), null);

        assertThat(authorities(jwt)).isEmpty();
    }

    @Test
    void should_ignore_malformed_role_claims() {
        properties.setUseRealmRoles(true);
        Jwt jwt = jwt(Map.of(RESOURCE_ID, "not-a-map"), Map.of("roles", "not-a-list"));

        assertThat(authorities(jwt)).isEmpty();
    }

    @Test
    void should_use_principal_attribute_as_name() {
        Jwt jwt = jwt(clientRoles("admin"), null);

        assertThat(new JwtAuthConverter(properties).convert(jwt).getName()).isEqualTo("jane.doe");
    }

    @Test
    void should_merge_the_scopes_with_the_resource_roles() {
        // The converter delegates to JwtGrantedAuthoritiesConverter as well as reading the role claims,
        // so a token's scopes reach the authorities alongside its roles — with the SCOPE_ prefix Spring
        // adds. Nothing else pins that the delegation survives.
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("preferred_username", "jane.doe")
                .claim("scope", "read write")
                .claim("resource_access", clientRoles("admin"))
                .build();

        assertThat(authorities(jwt)).containsExactlyInAnyOrder("SCOPE_read", "SCOPE_write", "admin");
    }

    @Test
    void should_name_the_principal_after_the_subject_when_no_attribute_is_configured() {
        // The documented default: with no principal-attribute, the name is the `sub` claim. The other
        // principal test configures one, so without this case the fallback is never exercised.
        properties.setPrincipalAttribute(null);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("sub", "subject-id")
                .claim("resource_access", clientRoles("admin"))
                .build();

        assertThat(new JwtAuthConverter(properties).convert(jwt).getName()).isEqualTo("subject-id");
    }

    private Set<String> authorities(Jwt jwt) {
        return new JwtAuthConverter(properties).convert(jwt).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    private Map<String, Object> clientRoles(String... roles) {
        return Map.of(RESOURCE_ID, Map.of("roles", List.of(roles)));
    }

    private Map<String, Object> realmRoles(String... roles) {
        return Map.of("roles", List.of(roles));
    }

    private Jwt jwt(Map<String, Object> resourceAccess, Map<String, Object> realmAccess) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("preferred_username", "jane.doe");
        if (resourceAccess != null) {
            builder.claim("resource_access", resourceAccess);
        }
        if (realmAccess != null) {
            builder.claim("realm_access", realmAccess);
        }
        return builder.build();
    }
}
