package dev.marcella.amortization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AmortizationCalculatorTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    // Reference values below were computed independently (Python Decimal), not with this code.

    @Test
    void priceMatchesReferenceValues() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("100000", "1", 12), AmortizationSystem.PRICE);

        assertEquals(12, s.size());
        Installment first = s.get(0);
        assertEquals(bd("8884.88"), first.payment());
        assertEquals(bd("1000.00"), first.interest());
        assertEquals(bd("7884.88"), first.amortization());
        assertEquals(bd("92115.12"), first.balance());

        Installment last = s.get(11);
        assertEquals(bd("8884.85"), last.payment()); // absorbs rounding
        assertEquals(bd("0.00"), last.balance());

        assertEquals(bd("6618.53"), AmortizationCalculator.summarize(s).totalInterest());
    }

    @Test
    void sacMatchesReferenceValues() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("12000", "1", 12), AmortizationSystem.SAC);

        assertEquals(bd("1120.00"), s.get(0).payment());
        assertEquals(bd("1000.00"), s.get(0).amortization());
        assertEquals(bd("1010.00"), s.get(11).payment());
        assertEquals(bd("0.00"), s.get(11).balance());
        assertEquals(bd("780.00"), AmortizationCalculator.summarize(s).totalInterest());
    }

    @ParameterizedTest
    @EnumSource(AmortizationSystem.class)
    void amortizationsAlwaysSumToPrincipalAndBalanceEndsAtZero(AmortizationSystem system) {
        // awkward numbers on purpose, to force rounding differences
        Loan loan = Loan.ofMonthlyPercent("98765.43", "1.37", 47);
        List<Installment> s = AmortizationCalculator.schedule(loan, system);

        BigDecimal sum = s.stream().map(Installment::amortization).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(loan.principal(), sum);
        assertEquals(0, s.get(s.size() - 1).balance().signum());
    }

    @ParameterizedTest
    @EnumSource(AmortizationSystem.class)
    void everyRowIsConsistent(AmortizationSystem system) {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("50000", "0.9", 36), system);
        BigDecimal previous = bd("50000");
        for (Installment r : s) {
            assertEquals(r.payment(), r.interest().add(r.amortization()));
            assertEquals(previous.subtract(r.amortization()), r.balance());
            previous = r.balance();
        }
    }

    @Test
    void priceInstallmentsAreConstantExceptTheLastOne() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("30000", "1.2", 24), AmortizationSystem.PRICE);
        BigDecimal fixed = s.get(0).payment();
        for (int i = 0; i < s.size() - 1; i++) {
            assertEquals(fixed, s.get(i).payment());
        }
        // rounding difference in the last installment stays tiny
        assertTrue(s.get(s.size() - 1).payment().subtract(fixed).abs().compareTo(bd("0.50")) < 0);
    }

    @Test
    void sacPaymentsDecreaseOverTime() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("30000", "1.2", 24), AmortizationSystem.SAC);
        for (int i = 1; i < s.size(); i++) {
            assertTrue(s.get(i).payment().compareTo(s.get(i - 1).payment()) <= 0);
        }
    }

    @Test
    void sacCostsLessInterestThanPriceForTheSameLoan() {
        Loan loan = Loan.ofMonthlyPercent("200000", "0.95", 120);
        BigDecimal price = AmortizationCalculator.summarize(AmortizationCalculator.schedule(loan, AmortizationSystem.PRICE)).totalInterest();
        BigDecimal sac = AmortizationCalculator.summarize(AmortizationCalculator.schedule(loan, AmortizationSystem.SAC)).totalInterest();
        assertTrue(sac.compareTo(price) < 0);
    }

    @ParameterizedTest
    @EnumSource(AmortizationSystem.class)
    void zeroInterestSplitsPrincipalEvenly(AmortizationSystem system) {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("1200", "0", 12), system);
        assertEquals(bd("0.00"), AmortizationCalculator.summarize(s).totalInterest());
        assertEquals(bd("100.00"), s.get(0).payment());
        assertEquals(bd("0.00"), s.get(11).balance());
    }

    @Test
    void singleInstallmentPaysEverythingPlusOneMonthOfInterest() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("1000", "2", 1), AmortizationSystem.PRICE);
        assertEquals(1, s.size());
        assertEquals(bd("1020.00"), s.get(0).payment());
    }

    @Test
    void invalidLoansAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Loan.ofMonthlyPercent("0", "1", 12));
        assertThrows(IllegalArgumentException.class, () -> Loan.ofMonthlyPercent("-5", "1", 12));
        assertThrows(IllegalArgumentException.class, () -> Loan.ofMonthlyPercent("1000", "-1", 12));
        assertThrows(IllegalArgumentException.class, () -> Loan.ofMonthlyPercent("1000", "1", 0));
    }

    @Test
    void annualEffectiveRateConvertsToMonthly() {
        // 12.6825% a year is 1% a month, since 1.01^12 = 1.126825
        BigDecimal monthly = Loan.monthlyFromAnnualEffective(bd("0.126825"));
        assertTrue(monthly.subtract(bd("0.01")).abs().compareTo(bd("0.000001")) < 0);
        assertThrows(IllegalArgumentException.class, () -> Loan.monthlyFromAnnualEffective(bd("-1")));
    }

    @Test
    void scheduleIsImmutable() {
        List<Installment> s = AmortizationCalculator.schedule(Loan.ofMonthlyPercent("1000", "1", 3), AmortizationSystem.SAC);
        assertThrows(UnsupportedOperationException.class, () -> s.add(s.get(0)));
    }
}
