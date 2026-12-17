package idempotencyfixture.entrypoint.api.sales.response;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Body of the sample response.
 */
public record SaleResponse(String number, String customer, BigDecimal amount, Instant createdAt) {
}
