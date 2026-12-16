package com.easyms.rest.ms.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * @author khames.
 */
public class AmountUtils {

    private static final int DECIMALS = 2;

    public static String amountAsCents(BigDecimal amount) {
        return amount.multiply(new BigDecimal(100)).toBigInteger().toString();
    }

    public static BigDecimal rounded(String amount) {
        return rounded(new BigDecimal(amount));
    }

    public static BigDecimal rounded(BigDecimal amount) {
        return amount.setScale(DECIMALS, RoundingMode.HALF_EVEN);
    }

    public static BigDecimal rounded(BigDecimal amount, int scale, RoundingMode roundingMode) {
        return amount.setScale(scale, roundingMode);
    }

    /**
     * Divides at the target scale, in one operation.
     *
     * <p>{@code BigDecimal.divide(divisor, roundingMode)} returns a quotient with the scale of the
     * DIVIDEND, so dividing a value that carries no decimals rounded the result to a whole number
     * before anything else could happen: one third of {@code 1} came out as {@code 0}, and the
     * {@code setScale(2)} applied afterwards could only pad it to {@code 0.00}. The precision was
     * already gone.
     *
     * <p>{@code divide(divisor, scale, roundingMode)} computes the quotient to the requested number of
     * decimals directly, which is what every caller meant.
     */
    public static BigDecimal divide(BigDecimal b1, BigDecimal b2) {
        return b1.divide(b2, DECIMALS, RoundingMode.HALF_EVEN);
    }

    public static BigDecimal divide(BigDecimal b1, BigDecimal b2, int scale, RoundingMode roundingMode) {
        return b1.divide(b2, scale, roundingMode);
    }

}
