package co.hielosgm.model.idempotency.entity;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import java.util.UUID;

/**
 * NFR-DATA-003: one request that claimed a key: the organization, the key, the operation it runs
 * and the fingerprint of its data.
 *
 * <p>Keys are unique per organization. A retry is the same request when it runs the same operation
 * with the same fingerprint; otherwise the key was reused for a different request.
 *
 * @param organizationId the organization that owns the key
 * @param key the key sent by the frontend
 * @param operation the name of the operation, for example {@code sales.register-sale}
 * @param requestFingerprint the SHA-256 of the request data, in hexadecimal
 */
public record IdempotencyRecord(UUID organizationId, IdempotencyKeyValue key, String operation,
        String requestFingerprint) {

    /**
     * Rejects missing or blank values.
     */
    public IdempotencyRecord {
        if (organizationId == null || key == null) {
            throw new IllegalArgumentException("The organization and the idempotency key are required");
        }
        if (isBlank(operation) || isBlank(requestFingerprint)) {
            throw new IllegalArgumentException("The operation and the request fingerprint are required");
        }
    }

    /**
     * Tells whether another request with the same key is a retry of this one.
     */
    public boolean sameRequestAs(IdempotencyRecord other) {
        return operation.equals(other.operation()) && requestFingerprint.equals(other.requestFingerprint());
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
