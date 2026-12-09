package idempotencyfixture.sales.controller;

import java.math.BigDecimal;

/**
 * Body of the sample request.
 */
public record RegisterSaleRequest(String customer, BigDecimal amount) {
}
