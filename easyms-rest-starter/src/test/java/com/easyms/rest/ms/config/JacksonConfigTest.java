package com.easyms.rest.ms.config;

import com.fasterxml.jackson.annotation.JsonFormat;
// Jackson 3 moved the databind classes to tools.jackson; the ANNOTATIONS stayed under
// com.fasterxml.jackson.annotation, so the two package roots coexist in this file on purpose.
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
// Boot 4 moved it out of spring-boot-autoconfigure into its own spring-boot-jackson module, and the
// package followed: org.springframework.boot.autoconfigure.jackson -> org.springframework.boot.jackson.autoconfigure.
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * What the starter's Jackson configuration decides for every service that depends on it.
 *
 * <p>These four settings are part of the API contract of every consumer — how a date is written, what
 * happens to a field the model does not know, whether a lone value is accepted where a list is
 * expected. Changing one silently changes every service's payloads, and nothing pinned them.
 *
 * <p>The mapper is built through {@link JacksonAutoConfiguration}, as Spring Boot builds the real one,
 * rather than by applying the customizer by hand: the point is partly that the customizer IS picked up.
 */
class JacksonConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
            .withUserConfiguration(JacksonConfig.class);

    @Test
    void dates_are_written_as_text_not_as_a_number_of_seconds() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);
            OffsetDateTime instant = OffsetDateTime.of(2026, 3, 1, 10, 15, 0, 0, ZoneOffset.UTC);

            String json = mapper.writeValueAsString(new Moment(instant));

            // An ISO-8601 date-time, not an epoch count. The assertion is on the SHAPE and on the
            // instant surviving a round trip, never on the literal text: the configuration also sets
            // the mapper's time zone to the system default, so the same instant is written as 10:15Z in
            // London and 11:15+01:00 in Paris. Worth knowing — two instances of one service in
            // different zones produce different payloads for the same data — and worth not asserting,
            // or this test would only pass on the machine that wrote it.
            assertThat(json).matches("\\{\"at\":\"2026-03-01T\\d{2}:15:00([+-]\\d{2}:\\d{2}|Z)\"}");
            assertThat(mapper.readValue(json, Moment.class).at.toInstant())
                    .isEqualTo(instant.toInstant());
        });
    }

    @Test
    void the_java_time_module_is_registered_so_a_local_date_round_trips() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            Day read = mapper.readValue("{\"day\":\"2026-03-01\"}", Day.class);

            assertThat(read.day).isEqualTo(LocalDate.of(2026, 3, 1));
        });
    }

    @Test
    void an_unknown_field_is_ignored_rather_than_rejected() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            // The contract a producer relies on when it adds a field: older consumers keep working.
            assertThatCode(() -> mapper.readValue("{\"day\":\"2026-03-01\",\"addedLater\":42}", Day.class))
                    .doesNotThrowAnyException();
        });
    }

    @Test
    void a_single_value_is_accepted_where_an_array_is_expected() {
        runner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);

            Tags read = mapper.readValue("{\"tags\":\"one\"}", Tags.class);

            assertThat(read.tags).containsExactly("one");
        });
    }

    static class Moment {
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        public OffsetDateTime at;

        Moment() {
        }

        Moment(OffsetDateTime at) {
            this.at = at;
        }
    }

    static class Day {
        public LocalDate day;
    }

    static class Tags {
        public List<String> tags;
    }
}
