package co.hielosgm.model.idempotency.value;

import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import java.util.Optional;

/**
 * NFR-DATA-003: what a confirmed request left for its retries: the request itself and its result,
 * empty when the operation returned nothing.
 *
 * @param record the request that claimed the key
 * @param result the original result
 * @param <T> the type of the result
 */
public record StoredOutcomeValue<T>(IdempotencyRecord record, Optional<T> result) {
}
