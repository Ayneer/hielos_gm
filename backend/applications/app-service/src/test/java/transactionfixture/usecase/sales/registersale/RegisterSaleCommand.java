package transactionfixture.usecase.sales.registersale;

import java.math.BigDecimal;

/**
 * Product and quantity sold, account that receives the money and the note kept in the audit.
 */
public record RegisterSaleCommand(long productId, int quantity, long accountId, BigDecimal amount,
        String auditNote) {
}
