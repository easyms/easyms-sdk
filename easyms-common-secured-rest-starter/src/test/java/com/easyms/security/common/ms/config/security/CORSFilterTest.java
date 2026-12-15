package com.easyms.security.common.ms.config.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CORSFilterTest {

    private final CORSFilter filter = new CORSFilter();
    private final FilterChain chain = mock(FilterChain.class);
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void should_expose_the_cors_headers_and_let_the_request_through() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/clients");

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo("*");
        assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
        assertThat(response.getHeader("Access-Control-Allow-Methods")).contains("GET", "POST", "PATCH", "DELETE", "OPTIONS");
        assertThat(response.getHeader("Access-Control-Allow-Headers")).contains("Authorization");
        verify(chain, times(1)).doFilter(request, response);
    }

    @Test
    void should_answer_a_preflight_itself_without_calling_the_chain() throws Exception {
        MockHttpServletRequest preflight = new MockHttpServletRequest("OPTIONS", "/api/v1/clients");

        filter.doFilter(preflight, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(chain, never()).doFilter(preflight, response);
    }
}
