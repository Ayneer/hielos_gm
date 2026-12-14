package transactionfixture.usecase.finance;

import java.math.BigDecimal;

/**
 * New balance of an account and the version the user saw when reading it.
 */
public record CorrectBalanceCommand(long accountId, BigDecimal balance, long readVersion) {
}
