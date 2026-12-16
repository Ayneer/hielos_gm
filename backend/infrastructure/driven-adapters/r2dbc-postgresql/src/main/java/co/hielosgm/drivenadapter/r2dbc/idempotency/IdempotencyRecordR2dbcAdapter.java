package co.hielosgm.drivenadapter.r2dbc.idempotency;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import co.hielosgm.model.idempotency.gateways.repository.IdempotencyRecordRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

/**
 * NFR-DATA-003: keys and results in {@code idempotency.idempotency_record} with R2DBC.
 *
 * <p>The claim is an {@code INSERT ... ON CONFLICT DO NOTHING} on the primary key (organization and
 * key). PostgreSQL makes it wait while another open transaction inserted the same key; when that one
 * is confirmed, the insert changes nothing, and when it is undone, the insert goes through. The
 * result is saved as {@code jsonb} with the JSON mapper of the application.
 */
@Component
public class IdempotencyRecordR2dbcAdapter implements IdempotencyRecordRepository {

    private static final String CLAIM = "INSERT INTO idempotency.idempotency_record"
            + " (organization_id, idempotency_key, operation, request_fingerprint, created_at)"
            + " VALUES (:organizationId, :key, :operation, :fingerprint, :createdAt)"
            + " ON CONFLICT (organization_id, idempotency_key) DO NOTHING";
    private static final String COMPLETE = "UPDATE idempotency.idempotency_record SET result = CAST(:result AS jsonb)"
            + " WHERE organization_id = :organizationId AND idempotency_key = :key";
    private static final String FIND = "SELECT organization_id, idempotency_key, operation, request_fingerprint,"
            + " CAST(result AS text) AS result FROM idempotency.idempotency_record"
            + " WHERE organization_id = :organizationId AND idempotency_key = :key";

    private final DatabaseClient client;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public IdempotencyRecordR2dbcAdapter(DatabaseClient client, JsonMapper jsonMapper, Clock clock) {
        this.client = client;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @Override
    public Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record) {
        return client.sql(CLAIM)
                .bind("organizationId", record.organizationId())
                .bind("key", record.key().value())
                .bind("operation", record.operation())
                .bind("fingerprint", record.requestFingerprint())
                .bind("createdAt", Instant.now(clock))
                .fetch()
                .rowsUpdated()
                .map(inserted -> inserted == 1);
    }

    @Override
    public Mono<Void> saveResult(IdempotencyRecord record, Object result) {
        DatabaseClient.GenericExecuteSpec update = client.sql(COMPLETE)
                .bind("organizationId", record.organizationId())
                .bind("key", record.key().value());
        update = result == null
                ? update.bindNull("result", String.class)
                : update.bind("result", jsonMapper.writeValueAsString(result));
        return update.then();
    }

    @Override
    public <T> Mono<StoredOutcomeValue<T>> findStoredOutcome(IdempotencyRecord record, Class<T> resultType) {
        return client.sql(FIND)
                .bind("organizationId", record.organizationId())
                .bind("key", record.key().value())
                .map((row, metadata) -> new IdempotencyRecordRow(row.get("organization_id", UUID.class),
                        row.get("idempotency_key", UUID.class), row.get("operation", String.class),
                        row.get("request_fingerprint", String.class), row.get("result", String.class)))
                .one()
                .map(row -> toOutcome(row, resultType));
    }

    private <T> StoredOutcomeValue<T> toOutcome(IdempotencyRecordRow row, Class<T> resultType) {
        IdempotencyRecord stored = new IdempotencyRecord(row.organizationId(),
                new IdempotencyKeyValue(row.idempotencyKey()), row.operation(), row.requestFingerprint());
        Optional<T> result = Optional.ofNullable(row.result()).map(json -> jsonMapper.readValue(json, resultType));
        return new StoredOutcomeValue<>(stored, result);
    }
}
