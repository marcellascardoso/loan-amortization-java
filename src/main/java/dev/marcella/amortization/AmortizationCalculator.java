package dev.marcella.amortization;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds amortization schedules with {@link BigDecimal} (no floating point money).
 *
 * <p>Every row is rounded to 2 decimals (HALF_EVEN). The last installment absorbs the accumulated
 * rounding difference, so the final balance is always exactly zero and the amortizations always
 * add up to the principal.
 */
public final class AmortizationCalculator {

    private static final int MONEY_SCALE = 2;
    private static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_EVEN;
    private static final MathContext MC = new MathContext(30, RoundingMode.HALF_EVEN);

    private AmortizationCalculator() {
    }

    public static List<Installment> schedule(Loan loan, AmortizationSystem system) {
        return switch (system) {
            case PRICE -> price(loan);
            case SAC -> sac(loan);
        };
    }

    private static List<Installment> price(Loan loan) {
        BigDecimal payment = priceInstallment(loan);
        BigDecimal balance = loan.principal();
        List<Installment> rows = new ArrayList<>(loan.months());

        for (int n = 1; n <= loan.months(); n++) {
            BigDecimal interest = money(balance.multiply(loan.monthlyRate(), MC));
            boolean last = n == loan.months();
            BigDecimal amortization = last ? balance : payment.subtract(interest);
            BigDecimal paid = last ? amortization.add(interest) : payment;
            balance = balance.subtract(amortization);
            rows.add(new Installment(n, paid, interest, amortization, balance));
        }
        return Collections.unmodifiableList(rows);
    }

    private static List<Installment> sac(Loan loan) {
        BigDecimal constant = money(loan.principal().divide(BigDecimal.valueOf(loan.months()), MC));
        BigDecimal balance = loan.principal();
        List<Installment> rows = new ArrayList<>(loan.months());

        for (int n = 1; n <= loan.months(); n++) {
            BigDecimal interest = money(balance.multiply(loan.monthlyRate(), MC));
            BigDecimal amortization = n == loan.months() ? balance : constant;
            balance = balance.subtract(amortization);
            rows.add(new Installment(n, amortization.add(interest), interest, amortization, balance));
        }
        return Collections.unmodifiableList(rows);
    }

    /** Fixed installment of the Price system: {@code P * i / (1 - (1 + i)^-n)}. */
    static BigDecimal priceInstallment(Loan loan) {
        BigDecimal p = loan.principal();
        BigDecimal i = loan.monthlyRate();
        if (i.signum() == 0) {
            return money(p.divide(BigDecimal.valueOf(loan.months()), MC));
        }
        BigDecimal growth = BigDecimal.ONE.add(i).pow(loan.months(), MC); // (1 + i)^n
        BigDecimal payment = p.multiply(i, MC).multiply(growth, MC).divide(growth.subtract(BigDecimal.ONE), MC);
        return money(payment);
    }

    public static Summary summarize(List<Installment> schedule) {
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal interest = BigDecimal.ZERO;
        for (Installment row : schedule) {
            paid = paid.add(row.payment());
            interest = interest.add(row.interest());
        }
        return new Summary(paid, interest);
    }

    /** Totals of a schedule. */
    public record Summary(BigDecimal totalPaid, BigDecimal totalInterest) {
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, MONEY_ROUNDING);
    }
}
