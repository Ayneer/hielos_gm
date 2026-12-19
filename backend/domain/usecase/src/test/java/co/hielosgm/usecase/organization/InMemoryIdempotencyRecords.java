package co.hielosgm.usecase.organization;

import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.gateways.repository.IdempotencyRecordRepository;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: a double of the idempotency table that keeps the claimed keys and their results.
 */
public final class InMemoryIdempotencyRecords implements IdempotencyRecordRepository {

    public final Map<List<Object>, IdempotencyRecord> claimed = new HashMap<>();
    private final Map<List<Object>, Optional<Object>> stored = new HashMap<>();

    @Override
    public Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record) {
        return Mono.fromSupplier(() -> claimed.putIfAbsent(id(record), record) == null);
    }

    @Override
    public Mono<Void> saveResult(IdempotencyRecord record, Object result) {
        return Mono.fromRunnable(() -> stored.put(id(record), Optional.ofNullable(result)));
    }

    @Override
    public <T> Mono<StoredOutcomeValue<T>> findStoredOutcome(IdempotencyRecord record, Class<T> resultType) {
        return Mono.justOrEmpty(claimed.get(id(record)))
                .map(saved -> new StoredOutcomeValue<>(saved, stored.get(id(record)).map(resultType::cast)));
    }

    private static List<Object> id(IdempotencyRecord record) {
        return List.of(record.organizationId(), record.key());
    }
}
