package com.easyms.test;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TestJWTUtils {
    public final static String DEFAULT_ISSUER = "http://localhost:8080/realms/oauth-kk";
    public final static String DEFAULT_CLIENT_ID = "oauth-kk-client";

    private final static String SECRET = "q3t6w9z$C&F)J@NcRfUjXnZr4u7x!A%D";
    private final static NimbusJwtEncoder JWT_ENCODER;
    private final static NimbusJwtDecoder JWT_DECODER;

    static {
        SecretKey key = new SecretKeySpec(SECRET.getBytes(), JWSAlgorithm.HS256.getName());

        JWKSource<SecurityContext> immutableSecret = new ImmutableSecret<>(key);
        JWT_ENCODER = new NimbusJwtEncoder(immutableSecret);

        JWT_DECODER = NimbusJwtDecoder.withSecretKey(key).build();
    }

    private TestJWTUtils() {
    }

    public static String encode(String... clientRoles) {
        return encode(DEFAULT_ISSUER, DEFAULT_CLIENT_ID, Arrays.asList(clientRoles), List.of());
    }

    public static String encodeClientRoles(String clientId, String... clientRoles) {
        return encode(DEFAULT_ISSUER, clientId, Arrays.asList(clientRoles), List.of());
    }

    public static String encodeRealmRoles(String... realmRoles) {
        return encode(DEFAULT_ISSUER, DEFAULT_CLIENT_ID, List.of(), Arrays.asList(realmRoles));
    }

    public static String encode(String issuer, String clientId,
                                Collection<String> clientRoles, Collection<String> realmRoles) {
        JwtClaimsSet.Builder claimsSet = JwtClaimsSet.builder().issuer(issuer);
        if (!clientRoles.isEmpty()) {
            Map<String, Object> resourceAccess = new HashMap<>();
            resourceAccess.put(clientId, Map.of("roles", List.copyOf(clientRoles)));
            claimsSet.claim("resource_access", resourceAccess);
        }
        if (!realmRoles.isEmpty()) {
            claimsSet.claim("realm_access", Map.of("roles", List.copyOf(realmRoles)));
        }
        JwsHeader jwsHeader = JwsHeader.with(JWSAlgorithm.HS256::getName).build();
        return JWT_ENCODER.encode(JwtEncoderParameters.from(jwsHeader, claimsSet.build())).getTokenValue();
    }

    public static Jwt decode(String jwtToken) {
        return JWT_DECODER.decode(jwtToken);
    }
}
