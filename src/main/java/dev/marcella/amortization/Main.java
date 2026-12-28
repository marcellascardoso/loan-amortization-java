package dev.marcella.amortization;

import java.util.List;
import java.util.Locale;

/** Command line entry point: {@code java -jar loan-amortization.jar 100000 1.0 12 price}. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length != 4) {
            System.err.println("Usage: <principal> <monthlyRatePercent> <months> <price|sac>");
            System.err.println("Example: 100000 1.0 12 price");
            System.exit(2);
        }
        try {
            Loan loan = Loan.ofMonthlyPercent(args[0], args[1], Integer.parseInt(args[2]));
            AmortizationSystem system = AmortizationSystem.valueOf(args[3].toUpperCase(Locale.ROOT));
            print(AmortizationCalculator.schedule(loan, system), system);
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.exit(2);
        }
    }

    static void print(List<Installment> schedule, AmortizationSystem system) {
        System.out.printf("Amortization schedule (%s)%n", system);
        System.out.printf("%4s %14s %14s %14s %14s%n", "#", "Payment", "Interest", "Amortization", "Balance");
        for (Installment r : schedule) {
            System.out.printf(Locale.US, "%4d %,14.2f %,14.2f %,14.2f %,14.2f%n",
                    r.number(), r.payment(), r.interest(), r.amortization(), r.balance());
        }
        AmortizationCalculator.Summary s = AmortizationCalculator.summarize(schedule);
        System.out.printf(Locale.US, "%nTotal paid: %,.2f | Total interest: %,.2f%n", s.totalPaid(), s.totalInterest());
    }
}
