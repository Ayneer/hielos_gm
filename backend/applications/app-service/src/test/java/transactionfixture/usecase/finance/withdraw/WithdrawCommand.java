package transactionfixture.usecase.finance.withdraw;

import java.math.BigDecimal;

/**
 * MoneyValue to take out of an account.
 */
public record WithdrawCommand(long accountId, BigDecimal amount) {
}
