package idempotencyfixture.model.sales.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A sample sale; {@code id} is {@code null} until it is saved.
 */
public record Sale(Long id, UUID organizationId, String customer, BigDecimal amount, Instant createdAt) {
}
