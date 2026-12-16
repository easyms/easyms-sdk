package com.easyms.rest.ms.utils;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The rounding this SDK applies to every amount it serializes.
 *
 * <p>It is HALF_EVEN — banker's rounding — and not the HALF_UP most people picture: a half goes to the
 * nearest EVEN digit, so 2.345 becomes 2.34 while 2.355 becomes 2.36. A service that assumed HALF_UP
 * would be off by a cent on half its values, and nothing said which rule applied.
 */
class AmountUtilsTest {

    @Test
    void a_half_goes_to_the_even_digit_downwards() {
        assertThat(AmountUtils.rounded(new BigDecimal("2.345"))).isEqualByComparingTo("2.34");
    }

    @Test
    void a_half_goes_to_the_even_digit_upwards() {
        assertThat(AmountUtils.rounded(new BigDecimal("2.355"))).isEqualByComparingTo("2.36");
    }

    @Test
    void anything_that_is_not_a_half_rounds_to_the_nearest() {
        assertThat(AmountUtils.rounded(new BigDecimal("2.346"))).isEqualByComparingTo("2.35");
        assertThat(AmountUtils.rounded(new BigDecimal("2.344"))).isEqualByComparingTo("2.34");
    }

    @Test
    void the_scale_is_always_two_even_when_the_value_is_shorter() {
        assertThat(AmountUtils.rounded(new BigDecimal("2.3")).toPlainString()).isEqualTo("2.30");
    }

    @Test
    void a_negative_amount_rounds_by_the_same_rule() {
        assertThat(AmountUtils.rounded(new BigDecimal("-2.345"))).isEqualByComparingTo("-2.34");
    }

    @Test
    void the_string_form_parses_before_rounding() {
        assertThat(AmountUtils.rounded("2.345")).isEqualByComparingTo("2.34");
    }

    @Test
    void cents_TRUNCATE_the_remainder_rather_than_rounding_it() {
        // Not a typo and not the same rule as above: amountAsCents multiplies by 100 and takes the
        // integer part, so a third decimal is dropped, never rounded. 12.345 is 1234 cents here while
        // rounded() would have said 12.34 -> and 12.346 is still 1234, not 1235.
        assertThat(AmountUtils.amountAsCents(new BigDecimal("12.345"))).isEqualTo("1234");
        assertThat(AmountUtils.amountAsCents(new BigDecimal("12.346"))).isEqualTo("1234");
        assertThat(AmountUtils.amountAsCents(new BigDecimal("12.34"))).isEqualTo("1234");
    }

    @Test
    void a_division_keeps_two_decimals_when_the_dividend_already_has_them() {
        assertThat(AmountUtils.divide(new BigDecimal("1.00"), new BigDecimal("3")))
                .isEqualByComparingTo("0.33");
    }

    @Test
    void a_division_keeps_its_decimals_even_when_the_dividend_has_none() {
        // The case that was broken: BigDecimal.divide(divisor, roundingMode) returns a quotient with
        // the scale of the DIVIDEND, so `1` divided by 3 was rounded to a whole number — 0 — and the
        // setScale(2) applied afterwards could only pad it to 0.00. One third of one euro was reported
        // as zero. Dividing at the target scale in one operation is what fixes it.
        assertThat(AmountUtils.divide(BigDecimal.ONE, new BigDecimal("3")))
                .isEqualByComparingTo("0.33");
    }

    @Test
    void a_division_can_take_its_own_scale_and_rule() {
        assertThat(AmountUtils.divide(BigDecimal.ONE, new BigDecimal("3"), 4, RoundingMode.UP))
                .isEqualByComparingTo("0.3334");
    }

    @Test
    void a_division_rounds_half_to_even_like_the_rest_of_the_class() {
        // 2.5 thousandths exactly: HALF_EVEN keeps 0.02, where HALF_UP would answer 0.03.
        assertThat(AmountUtils.divide(new BigDecimal("0.05"), new BigDecimal("2")))
                .isEqualByComparingTo("0.02");
    }

    @Test
    void the_scale_of_a_division_is_always_the_one_asked_for() {
        assertThat(AmountUtils.divide(BigDecimal.ONE, new BigDecimal("4")).toPlainString())
                .isEqualTo("0.25");
        assertThat(AmountUtils.divide(new BigDecimal("10"), new BigDecimal("2")).toPlainString())
                .isEqualTo("5.00");
    }
}
