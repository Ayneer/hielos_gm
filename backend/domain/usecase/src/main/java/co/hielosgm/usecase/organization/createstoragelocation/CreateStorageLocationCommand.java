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
 * @param inventoryUnit the code of the unit that the user chose; the use case checks it
 * @param capacity the capacity in kg, as a decimal string; the use case checks it
 */
public record CreateStorageLocationCommand(RequesterValue requester, UUID siteId, IdempotencyKeyValue key,
        String name, String inventoryUnit, String capacity) {

    /**
     * Requires the requester and the key.
     */
    public CreateStorageLocationCommand {
        if (requester == null || key == null) {
            throw new IllegalArgumentException("The requester and the idempotency key are required");
        }
    }
}
