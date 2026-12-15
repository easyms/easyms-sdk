package com.easyms.security.oauth2.ms.config.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private static final String RESOURCE_ID = "easyms-app";

    private JwtAuthConverterProperties properties;
    private JwtAuthConverter converter;

    @BeforeEach
    void setUp() {
        properties = new JwtAuthConverterProperties();
        properties.setResourceId(RESOURCE_ID);
        converter = new JwtAuthConverter(properties);
    }

    @Test
    void should_map_the_resource_roles_to_authorities() {
        Jwt jwt = jwtWithResourceRoles(List.of("admin", "user"));

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(AuthorityUtils.authorityListToSet(token.getAuthorities())).containsExactlyInAnyOrder("admin", "user");
    }

    @Test
    void should_ignore_the_roles_of_another_resource() {
        Jwt jwt = jwtBuilder()
                .claim("resource_access", Map.of("another-app", Map.of("roles", List.of("admin"))))
                .build();

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void should_grant_no_authority_when_the_token_carries_no_resource_access() {
        Jwt jwt = jwtBuilder().build();

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void should_grant_no_authority_when_the_resource_declares_no_role() {
        Jwt jwt = jwtBuilder()
                .claim("resource_access", Map.of(RESOURCE_ID, Map.of()))
                .build();

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void should_merge_the_scopes_with_the_resource_roles() {
        Jwt jwt = jwtBuilder()
                .claim("scope", "read write")
                .claim("resource_access", Map.of(RESOURCE_ID, Map.of("roles", List.of("admin"))))
                .build();

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(token.getAuthorities().stream().map(GrantedAuthority::getAuthority))
                .containsExactlyInAnyOrder("SCOPE_read", "SCOPE_write", "admin");
    }

    @Test
    void should_name_the_principal_after_the_subject_by_default() {
        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwtWithResourceRoles(List.of("admin")));

        assertThat(token.getName()).isEqualTo("subject-id");
    }

    @Test
    void should_name_the_principal_after_the_configured_claim() {
        properties.setPrincipalAttribute("preferred_username");

        JwtAuthenticationToken token = (JwtAuthenticationToken) converter.convert(jwtWithResourceRoles(List.of("admin")));

        assertThat(token.getName()).isEqualTo("jean.dupont@toto.com");
    }

    private Jwt jwtWithResourceRoles(List<String> roles) {
        return jwtBuilder()
                .claim("resource_access", Map.of(RESOURCE_ID, Map.of("roles", roles)))
                .build();
    }

    private Jwt.Builder jwtBuilder() {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("subject-id")
                .claim("preferred_username", "jean.dupont@toto.com");
    }
}
