package com.easyms.sampleapp.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * A real Keycloak, for integration tests of the secured starter.
 *
 * <p>The unit tests of this module authenticate with {@code @WithMockUser}, and the SDK's
 * {@code TestSecurityConfig} offers a decoder that reads locally forged tokens. Both stop short of what
 * breaks in production: neither validates an issuer, fetches a JWK set, or sees the claim shape a real
 * Keycloak emits. This support class runs the server, and the tests drive the application with tokens
 * that server minted.
 *
 * <p>The container is started once for the whole suite and never stopped: Testcontainers' Ryuk removes
 * it when the JVM ends, and starting one Keycloak per test class would multiply a thirty-second startup
 * by the number of classes.
 *
 * <p>Users are created here rather than taken from the imported realm, whose fixtures carry HASHED
 * credentials — a password grant needs a password, and inventing one that happens to match is not
 * possible. Creating them also lets each test state exactly which roles it is about.
 */
public final class KeycloakSupport {

    public static final String REALM = "oauth-kk";
    public static final String CLIENT_ID = "oauth-kk-client";
    /** Realm roles the imported realm defines; the sample's users hold these and no client role. */
    public static final String ROLE_ADMIN = "app_admin";
    public static final String ROLE_USER = "app_user";

    private static final String IMAGE = "quay.io/keycloak/keycloak:26.1.4";
    private static final String ADMIN = "admin";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private static final GenericContainer<?> KEYCLOAK = new GenericContainer<>(IMAGE)
            .withExposedPorts(8080)
            .withEnv("KC_BOOTSTRAP_ADMIN_USERNAME", ADMIN)
            .withEnv("KC_BOOTSTRAP_ADMIN_PASSWORD", ADMIN)
            // The realm is the one the starter's docker-compose imports, copied into this module's test
            // resources: a test must not read another module's sources, and the copy keeps the fixture
            // next to the tests that depend on it.
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("keycloak/realm-export.json"),
                    "/opt/keycloak/data/import/realm-export.json")
            .withCommand("start-dev", "--import-realm")
            // Readiness is the realm's own discovery document, not the server's root: the server answers
            // before the import has finished, and a test that starts then fails on a realm that does not
            // exist yet.
            .waitingFor(Wait.forHttp("/realms/" + REALM + "/.well-known/openid-configuration")
                    .forPort(8080).forStatusCode(200))
            .withStartupTimeout(Duration.ofMinutes(3));

    private KeycloakSupport() {
    }

    public static synchronized void start() {
        if (!KEYCLOAK.isRunning()) {
            KEYCLOAK.start();
        }
    }

    public static String baseUrl() {
        return "http://" + KEYCLOAK.getHost() + ":" + KEYCLOAK.getMappedPort(8080);
    }

    public static String issuerUri() {
        return baseUrl() + "/realms/" + REALM;
    }

    public static String jwkSetUri() {
        return issuerUri() + "/protocol/openid-connect/certs";
    }

    /**
     * Points the application at this Keycloak — all three keys, because two prefixes decide.
     *
     * <p>{@code EasyMsSecuredAutoConfiguration} builds its {@code JwtDecoder} from
     * {@code jwt.auth.converter.jwk-set-uri} and never reads the standard
     * {@code spring.security.oauth2.resourceserver.jwt.*}. Setting only the standard keys leaves the
     * decoder pointed wherever it was, and every call fails with "Couldn't retrieve remote JWK set" —
     * measured here before this method existed. Registering them in one place is what stops the three
     * test classes from each discovering it again.
     */
    public static void registerResourceServer(org.springframework.test.context.DynamicPropertyRegistry registry) {
        start();
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", KeycloakSupport::issuerUri);
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", KeycloakSupport::jwkSetUri);
        registry.add("jwt.auth.converter.jwk-set-uri", KeycloakSupport::jwkSetUri);
    }

    /** Creates a user holding exactly the given REALM roles, and returns an access token for it. */
    public static String tokenForUserWithRealmRoles(String username, String... realmRoles) {
        String password = username + "-pwd";
        String adminToken = token("master", "admin-cli", ADMIN, ADMIN);
        createUser(adminToken, username, password);
        grantRealmRoles(adminToken, username, realmRoles);
        return token(REALM, CLIENT_ID, username, password);
    }

    private static void createUser(String adminToken, String username, String password) {
        String body = String.format(
                "{\"username\":\"%s\",\"enabled\":true,\"emailVerified\":true,"
                        + "\"credentials\":[{\"type\":\"password\",\"value\":\"%s\",\"temporary\":false}]}",
                username, password);
        HttpResponse<String> response = send(HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/admin/realms/" + REALM + "/users"))
                .header("Authorization", "Bearer " + adminToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)));
        // 409 means a previous test in the same JVM created it: the user is what we want, so it is a
        // success. Any other non-2xx is not.
        if (response.statusCode() != 201 && response.statusCode() != 409) {
            throw new IllegalStateException("creating " + username + " answered " + response.statusCode()
                    + ": " + response.body());
        }
    }

    private static void grantRealmRoles(String adminToken, String username, String... realmRoles) {
        String userId = userId(adminToken, username);
        String roles = Arrays.stream(realmRoles)
                .map(role -> representation(adminToken, role))
                .collect(Collectors.joining(",", "[", "]"));
        HttpResponse<String> response = send(HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/admin/realms/" + REALM + "/users/" + userId
                        + "/role-mappings/realm"))
                .header("Authorization", "Bearer " + adminToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(roles)));
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("granting " + Arrays.toString(realmRoles) + " to " + username
                    + " answered " + response.statusCode() + ": " + response.body());
        }
    }

    private static String userId(String adminToken, String username) {
        HttpResponse<String> response = send(HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/admin/realms/" + REALM + "/users?username=" + username
                        + "&exact=true"))
                .header("Authorization", "Bearer " + adminToken)
                .GET());
        JsonNode found = read(response.body());
        if (!found.isArray() || found.isEmpty()) {
            throw new IllegalStateException("user " + username + " not found after creation");
        }
        return found.get(0).get("id").asText();
    }

    private static String representation(String adminToken, String role) {
        HttpResponse<String> response = send(HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/admin/realms/" + REALM + "/roles/" + role))
                .header("Authorization", "Bearer " + adminToken)
                .GET());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("realm role " + role + " not found in " + REALM
                    + " (status " + response.statusCode() + ") — the imported realm should define it");
        }
        return response.body();
    }

    private static String token(String realm, String clientId, String username, String password) {
        String form = "grant_type=password"
                + "&client_id=" + encode(clientId)
                + "&username=" + encode(username)
                + "&password=" + encode(password);
        HttpResponse<String> response = send(HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/realms/" + realm + "/protocol/openid-connect/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("token for " + username + " in " + realm + " answered "
                    + response.statusCode() + ": " + response.body());
        }
        return read(response.body()).get("access_token").asText();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) {
        try {
            return HTTP.send(request.timeout(Duration.ofSeconds(30)).build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException("Keycloak call failed", e);
        }
    }

    private static JsonNode read(String body) {
        try {
            return MAPPER.readTree(body);
        } catch (Exception e) {
            throw new IllegalStateException("unreadable Keycloak answer: " + body, e);
        }
    }
}
