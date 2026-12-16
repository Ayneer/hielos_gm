package co.hielosgm.model.idempotency.gateways.repository;

import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import reactor.core.publisher.Mono;

/**
 * NFR-DATA-003: the keys already used and the results of their requests.
 */
public interface IdempotencyRecordRepository {

    /**
     * Saves the key for this request unless the organization already has it. While another
     * transaction holds the same key, this one waits until it is confirmed or undone.
     *
     * @return {@code true} when this request got the key, {@code false} when it already existed
     */
    Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record);

    /**
     * Saves the result of the request that got the key; {@code null} when the operation returned nothing.
     */
    Mono<Void> saveResult(IdempotencyRecord record, Object result);

    /**
     * Reads the confirmed request that got the key of the given request, with its result.
     */
    <T> Mono<StoredOutcomeValue<T>> findStoredOutcome(IdempotencyRecord record, Class<T> resultType);
}
