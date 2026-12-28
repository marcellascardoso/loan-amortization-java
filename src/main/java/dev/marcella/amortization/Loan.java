package dev.marcella.amortization;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * A loan request.
 *
 * @param principal   amount borrowed, must be positive
 * @param monthlyRate interest rate per month as a fraction (0.01 = 1% a month), must not be negative
 * @param months      number of monthly installments, must be positive
 */
public record Loan(BigDecimal principal, BigDecimal monthlyRate, int months) {

    public Loan {
        if (principal == null || principal.signum() <= 0) {
            throw new IllegalArgumentException("principal must be positive");
        }
        if (monthlyRate == null || monthlyRate.signum() < 0) {
            throw new IllegalArgumentException("monthlyRate must not be negative");
        }
        if (months <= 0) {
            throw new IllegalArgumentException("months must be positive");
        }
    }

    /** Builds a loan from a percentage per month, e.g. {@code 1.0} for 1% a month. */
    public static Loan ofMonthlyPercent(String principal, String percentPerMonth, int months) {
        BigDecimal rate = new BigDecimal(percentPerMonth).divide(BigDecimal.valueOf(100), MathContext.DECIMAL64);
        return new Loan(new BigDecimal(principal), rate, months);
    }

    /**
     * Converts an effective annual rate (0.1268 = 12.68% a year) to its equivalent monthly rate:
     * {@code (1 + annual)^(1/12) - 1}, rounded to 10 decimal places.
     */
    public static BigDecimal monthlyFromAnnualEffective(BigDecimal annualRate) {
        if (annualRate == null || annualRate.compareTo(BigDecimal.ONE.negate()) <= 0) {
            throw new IllegalArgumentException("annualRate must be greater than -100%");
        }
        double monthly = Math.pow(1.0 + annualRate.doubleValue(), 1.0 / 12.0) - 1.0;
        return BigDecimal.valueOf(monthly).setScale(10, RoundingMode.HALF_EVEN);
    }
}
