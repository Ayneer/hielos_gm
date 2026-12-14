package idempotencyfixture.entrypoint.api.sales;

import java.math.BigDecimal;

/**
 * Body of the sample request.
 */
public record RegisterSaleRequest(String customer, BigDecimal amount) {
}
