package idempotencyfixture.usecase.sales.registersale;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The registered sample sale, with its number.
 */
public record SaleResult(String number, String customer, BigDecimal amount, Instant createdAt) {
}
