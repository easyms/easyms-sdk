package com.easyms.rest.ms.module;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The amount formatter: a BigDecimal written as a rounded STRING, and read back rounded.
 *
 * <p>Writing an amount as a JSON string rather than a number is a deliberate interoperability choice —
 * a consumer parsing JSON into a double would lose cents on some values — and it changes the payload
 * every consumer sees, so it belongs in a test.
 *
 * <p>The module is registered here by hand because nothing registers it: {@code JacksonConfig} adds
 * only the JavaTime module, and no other class in this SDK mentions {@code AmountModule}. It is a
 * capability a service opts into, and these tests are what tells a reader how.
 */
class AmountModuleTest {

    // Jackson 3 mappers are immutable: a module is added to a builder, not registered afterwards.
    private final ObjectMapper mapper = JsonMapper.builder().addModule(new AmountModule()).build();

    @Test
    void an_amount_is_written_as_a_string_not_as_a_number() throws Exception {
        String json = mapper.writeValueAsString(new Price(new BigDecimal("12.3")));

        assertThat(json).isEqualTo("{\"value\":\"12.30\"}");
    }

    @Test
    void an_amount_is_written_with_the_same_half_even_rounding_as_the_utilities() throws Exception {
        assertThat(mapper.writeValueAsString(new Price(new BigDecimal("2.345"))))
                .isEqualTo("{\"value\":\"2.34\"}");
        assertThat(mapper.writeValueAsString(new Price(new BigDecimal("2.355"))))
                .isEqualTo("{\"value\":\"2.36\"}");
    }

    @Test
    void an_amount_read_from_a_string_is_rounded_on_the_way_in() throws Exception {
        Price read = mapper.readValue("{\"value\":\"2.345\"}", Price.class);

        assertThat(read.value).isEqualByComparingTo("2.34");
    }

    @Test
    void an_amount_read_from_a_json_number_is_rounded_too() throws Exception {
        // The deserializer reads the token as text, so a producer sending a bare number is accepted.
        Price read = mapper.readValue("{\"value\":2.345}", Price.class);

        assertThat(read.value).isEqualByComparingTo("2.34");
    }

    static class Price {
        public BigDecimal value;

        Price() {
        }

        Price(BigDecimal value) {
            this.value = value;
        }
    }
}
