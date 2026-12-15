package com.easyms.sampleapp;

import com.easyms.test.AbstractTest;
import com.easyms.test.TestJWTUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(ITSecuredStarterChain.LocallySignedTokens.class)
class ITSecuredStarterChain extends AbstractTest {

    private static final String PROTECTED_ROUTE = "/api/v1/clients/{id}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Environment environment;

    @Test
    void should_carry_the_defaults_each_starter_ships_into_the_environment() {
        assertThat(environment.getProperty("swagger.paths")).isEqualTo("/api/**");
        assertThat(environment.getProperty("swagger.api.info.title")).isEqualTo("Easy-ms-Secured");
        assertThat(environment.getProperty("springdoc.show-actuator")).isEqualTo("false");
    }

    @Test
    void should_refuse_a_protected_route_when_no_token_is_sent() throws Exception {
        mockMvc.perform(get(PROTECTED_ROUTE, "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void should_serve_a_protected_route_to_a_token_carrying_the_expected_role() throws Exception {
        mockMvc.perform(get(PROTECTED_ROUTE, "1").header("Authorization", bearerOf("admin")))
                .andExpect(status().isOk());
    }

    @Test
    void should_refuse_a_protected_route_to_a_token_carrying_another_role() throws Exception {
        mockMvc.perform(get(PROTECTED_ROUTE, "1").header("Authorization", bearerOf("user")))
                .andExpect(status().isForbidden());
    }

    @Test
    void should_publish_the_openapi_description_without_a_token() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void should_publish_the_health_probe_without_a_token() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void should_expose_the_cors_headers_on_a_served_route() throws Exception {
        mockMvc.perform(get(PROTECTED_ROUTE, "1").header("Authorization", bearerOf("admin")))
                .andExpect(header().string("Access-Control-Allow-Origin", "*"))
                .andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.containsString("Authorization")));
    }

    @Test
    void should_answer_a_preflight_without_a_token() throws Exception {
        mockMvc.perform(options(PROTECTED_ROUTE, "1"))
                .andExpect(status().isOk());
    }

    private String bearerOf(String... roles) {
        return "Bearer " + TestJWTUtils.encode(roles);
    }

    @TestConfiguration
    static class LocallySignedTokens {

        @Bean
        @Primary
        JwtDecoder locallySignedJwtDecoder() {
            return TestJWTUtils::decode;
        }
    }
}
