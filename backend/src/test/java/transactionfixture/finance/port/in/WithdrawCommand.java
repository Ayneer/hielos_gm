package transactionfixture.finance.port.in;

import java.math.BigDecimal;

/**
 * Money to take out of an account.
 */
public record WithdrawCommand(long accountId, BigDecimal amount) {
}
