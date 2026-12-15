package com.easyms.rest.ms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
            .withUserConfiguration(JacksonConfig.class);

    @Test
    void should_write_dates_as_iso_text_and_never_as_a_timestamp() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            String json = mapper.writeValueAsString(Map.of("at", LocalDateTime.of(2026, 1, 2, 3, 4, 5)));

            assertThat(json).isEqualTo("{\"at\":\"2026-01-02T03:04:05\"}");
        });
    }

    @Test
    void should_ignore_a_property_the_target_type_does_not_declare() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            Payload payload = mapper.readValue("{\"name\":\"easyms\",\"removedLastYear\":42}", Payload.class);

            assertThat(payload.getName()).isEqualTo("easyms");
        });
    }

    @Test
    void should_read_a_single_value_as_a_one_element_array() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            Payload payload = mapper.readValue("{\"tags\":\"only-one\"}", Payload.class);

            assertThat(payload.getTags()).containsExactly("only-one");
        });
    }

    @Data
    static class Payload {
        private String name;
        private List<String> tags;
    }
}
