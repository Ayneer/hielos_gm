package transactionfixture.usecase.sales.registersale;

import java.math.BigDecimal;

/**
 * Stored sale, its state and the new balance of the account.
 */
public record SaleResult(long saleId, String status, BigDecimal accountBalance) {
}
