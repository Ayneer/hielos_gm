package idempotencyfixture.entrypoint.api.sales.request;

import java.math.BigDecimal;

/**
 * Body of the sample request.
 */
public record RegisterSaleRequest(String customer, BigDecimal amount) {
}
