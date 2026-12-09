package co.hielosgm.idempotency.adapter.persistence;

import java.util.UUID;

/**
 * NFR-DATA-003: a row of {@code idempotency.idempotency_record}, with the result as JSON text.
 *
 * @param organizationId the column {@code organization_id}
 * @param idempotencyKey the column {@code idempotency_key}
 * @param operation the column {@code operation}
 * @param requestFingerprint the column {@code request_fingerprint}
 * @param result the column {@code result}; {@code null} when the operation returned nothing
 */
public record IdempotencyRecordRow(UUID organizationId, UUID idempotencyKey, String operation,
        String requestFingerprint, String result) {
}
