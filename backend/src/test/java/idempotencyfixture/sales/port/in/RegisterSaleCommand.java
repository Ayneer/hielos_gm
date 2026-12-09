package idempotencyfixture.sales.port.in;

import co.hielosgm.idempotency.model.IdempotencyKey;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Registers a sample sale; the key comes from the header {@code Idempotency-Key}.
 */
public record RegisterSaleCommand(UUID organizationId, IdempotencyKey key, String customer, BigDecimal amount) {
}
