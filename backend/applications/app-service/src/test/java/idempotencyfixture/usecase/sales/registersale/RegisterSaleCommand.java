package idempotencyfixture.usecase.sales.registersale;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Registers a sample sale; the key comes from the header {@code Idempotency-Key}.
 */
public record RegisterSaleCommand(UUID organizationId, IdempotencyKeyValue key, String customer, BigDecimal amount) {
}
