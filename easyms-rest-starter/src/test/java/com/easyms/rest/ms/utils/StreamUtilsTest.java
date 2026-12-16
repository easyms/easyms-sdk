package com.easyms.rest.ms.utils;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The one thing this helper exists for: a null iterable yields an empty stream instead of throwing.
 */
class StreamUtilsTest {

    @Test
    void a_null_iterable_gives_an_empty_stream() {
        assertThat(StreamUtils.ofNullable(null).count()).isZero();
    }

    @Test
    void an_iterable_gives_its_elements_in_order() {
        assertThat(StreamUtils.ofNullable(List.of("a", "b")).collect(Collectors.toList()))
                .containsExactly("a", "b");
    }

    @Test
    void an_empty_iterable_gives_an_empty_stream() {
        assertThat(StreamUtils.ofNullable(List.<String>of()).count()).isZero();
    }
}
