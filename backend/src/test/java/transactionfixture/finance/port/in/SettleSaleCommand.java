package transactionfixture.finance.port.in;

import java.math.BigDecimal;

/**
 * Money received for a sale into an account.
 */
public record SettleSaleCommand(long accountId, BigDecimal amount) {
}
