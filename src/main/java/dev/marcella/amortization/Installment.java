package dev.marcella.amortization;

import java.math.BigDecimal;

/**
 * One row of the amortization schedule. All amounts are in currency units with 2 decimals.
 *
 * @param number       installment number, starting at 1
 * @param payment      total paid = interest + amortization
 * @param interest     interest charged on the opening balance
 * @param amortization part of the principal repaid
 * @param balance      outstanding principal after this payment
 */
public record Installment(int number, BigDecimal payment, BigDecimal interest, BigDecimal amortization, BigDecimal balance) {
}
