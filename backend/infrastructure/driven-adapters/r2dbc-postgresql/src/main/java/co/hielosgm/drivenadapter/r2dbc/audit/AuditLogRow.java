package co.hielosgm.drivenadapter.r2dbc.audit;

import java.time.Instant;
import java.util.UUID;

/**
 * NFR-SEC-004: a row of {@code audit.audit_log} to insert, with the changes as JSON text. The column
 * {@code id} is filled by PostgreSQL.
 *
 * @param entityType the column {@code entity_type}
 * @param entityId the column {@code entity_id}
 * @param action the column {@code action}
 * @param previousValue the column {@code previous_value}, JSON of the changed fields before the action
 * @param newValue the column {@code new_value}, JSON of the changed fields after the action
 * @param createdBy the column {@code created_by}
 * @param createdAt the column {@code created_at}
 * @param reason the column {@code reason}; {@code null} when it does not apply
 */
public record AuditLogRow(String entityType, String entityId, String action, String previousValue,
        String newValue, UUID createdBy, Instant createdAt, String reason) {
}
