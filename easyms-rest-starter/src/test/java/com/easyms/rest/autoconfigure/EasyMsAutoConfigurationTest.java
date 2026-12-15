package com.easyms.rest.autoconfigure;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class EasyMsAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(EasyMsAutoConfiguration.class));

    @Test
    void should_describe_the_api_from_the_swagger_properties() {
        runner.withPropertyValues(
                        "swagger.api.info.title=Easy-ms",
                        "swagger.api.info.version=2.0",
                        "swagger.api.info.contact.email=team@easyms.com",
                        "swagger.paths=/api/**")
                .run(context -> {
                    OpenAPI openAPI = context.getBean(OpenAPI.class);

                    assertThat(openAPI.getInfo().getTitle()).isEqualTo("Easy-ms");
                    assertThat(openAPI.getInfo().getVersion()).isEqualTo("2.0");
                    assertThat(openAPI.getInfo().getContact().getEmail()).isEqualTo("team@easyms.com");
                });
    }

    @Test
    void should_group_the_documented_paths_under_public() {
        runner.withPropertyValues("swagger.paths=/api/**")
                .run(context -> {
                    GroupedOpenApi grouped = context.getBean(GroupedOpenApi.class);

                    assertThat(grouped.getGroup()).isEqualTo("public");
                    assertThat(grouped.getPathsToMatch()).containsExactly("/api/**");
                });
    }

    @Test
    void should_step_aside_when_the_application_declares_its_own_openapi() {
        runner.withUserConfiguration(OwnOpenApi.class)
                .run(context -> assertThat(context.getBean(OpenAPI.class).getInfo().getTitle())
                        .isEqualTo("declared-by-the-application"));
    }

    @Configuration
    static class OwnOpenApi {
        @Bean
        OpenAPI openAPI() {
            return new OpenAPI().info(new Info().title("declared-by-the-application"));
        }
    }
}
