package transactionfixture.usecase.finance;

import java.math.BigDecimal;

/**
 * Money to take out of an account.
 */
public record WithdrawCommand(long accountId, BigDecimal amount) {
}
