# Loan Amortization Calculator

Price (French) and SAC amortization schedules in Java, with exact `BigDecimal` arithmetic and a test suite checked against independently computed reference values.

![java](https://img.shields.io/badge/Java-21-ED8B00) ![build](https://img.shields.io/badge/build-Maven-C71A36) ![tests](https://img.shields.io/badge/tests-JUnit_5-25A162) ![license](https://img.shields.io/badge/license-MIT-lightgrey)

## What it does

Given a loan (principal, monthly rate, number of months), it generates the full installment table: payment, interest, amortization and outstanding balance, plus total paid and total interest.

| System | Installment | Typical effect |
|---|---|---|
| **Price** | constant | lower first payment, more total interest |
| **SAC** | decreasing (constant amortization) | higher first payment, less total interest |

## Example

```text
$ java -jar target/loan-amortization-1.0.0.jar 12000 1.0 6 sac
Amortization schedule (SAC)
   #        Payment       Interest   Amortization        Balance
   1       2,120.00         120.00       2,000.00      10,000.00
   2       2,100.00         100.00       2,000.00       8,000.00
   3       2,080.00          80.00       2,000.00       6,000.00
   4       2,060.00          60.00       2,000.00       4,000.00
   5       2,040.00          40.00       2,000.00       2,000.00
   6       2,020.00          20.00       2,000.00           0.00

Total paid: 12,420.00 | Total interest: 420.00
```

```text
$ java -jar target/loan-amortization-1.0.0.jar 100000 1.0 12 price
...
  12       8,884.85          87.97       8,796.88           0.00

Total paid: 106,618.53 | Total interest: 6,618.53
```

Arguments: `<principal> <monthlyRatePercent> <months> <price|sac>`.

## Use it as a library

```java
Loan loan = Loan.ofMonthlyPercent("100000", "1.0", 12);
List<Installment> schedule = AmortizationCalculator.schedule(loan, AmortizationSystem.PRICE);
AmortizationCalculator.Summary totals = AmortizationCalculator.summarize(schedule);

// Annual effective rate -> equivalent monthly rate
BigDecimal monthly = Loan.monthlyFromAnnualEffective(new BigDecimal("0.126825")); // ~ 0.01
```

## Design decisions

- **`BigDecimal` for all money.** `double` accumulates representation errors, which is not acceptable for financial values.
- **Rounding policy is explicit**: each row is rounded to 2 decimals (HALF_EVEN) and the **last installment absorbs the accumulated rounding difference**. That guarantees two invariants for any input: the amortizations add up to exactly the principal, and the final balance is exactly `0.00`.
- **Immutable domain objects.** `Loan` and `Installment` are records; the returned schedule is an unmodifiable list. `Loan` validates its input in the constructor, so an invalid loan cannot exist.
- **Pure calculation, thin CLI.** All logic lives in `AmortizationCalculator`, with no I/O, so it is easy to test and reuse.

## Tests

```bash
mvn verify
```

15 test cases (JUnit 5), including:

- **Reference values** for Price and SAC, computed independently with Python `Decimal` and not with this code
- **Invariants** on awkward inputs (principal 98,765.43, 1.37% a month, 47 months): amortizations sum to the principal, balance ends at zero, every row satisfies `payment = interest + amortization`
- **Business properties**: SAC always costs less interest than Price for the same loan; Price installments are constant; SAC installments never increase
- **Edge cases**: zero interest, a single installment, invalid input, rate conversion

Continuous integration runs `mvn verify` on every push (GitHub Actions, Java 21).

## Scope and limits

This is a learning and portfolio project. It does not model fees, insurance, IOF/taxes, grace periods or inflation indexation, and it is not financial advice.

## Project layout

```
src/main/java/dev/marcella/amortization/
  Loan.java                  validated loan input + rate conversion
  Installment.java           one schedule row (record)
  AmortizationSystem.java    PRICE | SAC
  AmortizationCalculator.java schedule + summary
  Main.java                  command line
src/test/java/.../AmortizationCalculatorTest.java
```
