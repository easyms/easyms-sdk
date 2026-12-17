package com.easyms.security.common.ms.config.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoutesHandlerTest {

    private final RoutesHandler routesHandler = new RoutesHandler() {
    };

    @Test
    void should_open_the_documentation_and_error_routes_by_default() {
        assertThat(routesHandler.technicalEndPoints()).contains(
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs",
                "/v3/api-docs/**",
                "/webjars/**",
                "/favicon.ico",
                "/error");
    }

    @Test
    void should_open_no_business_route_until_the_application_declares_one() {
        assertThat(routesHandler.publicEndpoints()).isEmpty();
    }
}
