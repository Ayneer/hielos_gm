package transactionfixture.usecase.finance.settlesale;

import java.math.BigDecimal;

/**
 * MoneyValue received for a sale into an account.
 */
public record SettleSaleCommand(long accountId, BigDecimal amount) {
}
