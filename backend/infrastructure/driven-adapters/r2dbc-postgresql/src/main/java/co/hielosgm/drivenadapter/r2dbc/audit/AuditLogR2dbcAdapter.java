package co.hielosgm.drivenadapter.r2dbc.audit;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.audit.gateways.repository.AuditLogRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

/**
 * NFR-SEC-004: the audit log in {@code audit.audit_log} with R2DBC.
 *
 * <p>It only inserts. The changes are saved as {@code jsonb} with the JSON mapper of the application,
 * and PostgreSQL gives the id with {@code gen_random_uuid()}, which does not block the reactive thread
 * as a {@code SecureRandom} in Java would.
 * The table itself rejects {@code UPDATE}, {@code DELETE} and {@code TRUNCATE} with a trigger.
 */
@Component
public class AuditLogR2dbcAdapter implements AuditLogRepository {

    private static final String APPEND = "INSERT INTO audit.audit_log"
            + " (entity_type, entity_id, action, previous_value, new_value, created_by, created_at, reason)"
            + " VALUES (:entityType, :entityId, :action, CAST(:previousValue AS jsonb),"
            + " CAST(:newValue AS jsonb), :createdBy, :createdAt, :reason)";

    private final DatabaseClient client;
    private final JsonMapper jsonMapper;

    public AuditLogR2dbcAdapter(DatabaseClient client, JsonMapper jsonMapper) {
        this.client = client;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Mono<Void> append(AuditEntry entry) {
        return Mono.fromSupplier(() -> toRow(entry)).flatMap(this::insert);
    }

    private AuditLogRow toRow(AuditEntry entry) {
        return new AuditLogRow(entry.entityType(), entry.entityId(), entry.action(),
                jsonMapper.writeValueAsString(entry.previousValue()), jsonMapper.writeValueAsString(entry.newValue()),
                entry.createdBy(), entry.createdAt(), entry.reason());
    }

    private Mono<Void> insert(AuditLogRow row) {
        DatabaseClient.GenericExecuteSpec insert = client.sql(APPEND)
                .bind("entityType", row.entityType())
                .bind("entityId", row.entityId())
                .bind("action", row.action())
                .bind("previousValue", row.previousValue())
                .bind("newValue", row.newValue())
                .bind("createdBy", row.createdBy())
                .bind("createdAt", row.createdAt());
        insert = row.reason() == null ? insert.bindNull("reason", String.class) : insert.bind("reason", row.reason());
        return insert.then();
    }
}
