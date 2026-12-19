package co.hielosgm.usecase.organization.createstoragelocation;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-002: the data to create a storage location in the active site.
 *
 * @param requester the requester of the session
 * @param siteId the active site of the request; the use case checks it
 * @param key the idempotency key of the attempt (NFR-DATA-003)
 * @param name the name as the user wrote it; the use case checks it
 * @param unitId the measurement unit that the user chose (FR-CAT-004); the use case checks it
 * @param capacity the capacity in that unit, as a decimal string; the use case checks it
 */
public record CreateStorageLocationCommand(RequesterValue requester, UUID siteId, IdempotencyKeyValue key,
        String name, UUID unitId, String capacity) {

    /**
     * Requires the requester and the key.
     */
    public CreateStorageLocationCommand {
        if (requester == null || key == null) {
            throw new IllegalArgumentException("The requester and the idempotency key are required");
        }
    }
}
