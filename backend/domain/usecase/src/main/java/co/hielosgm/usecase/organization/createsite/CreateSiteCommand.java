package co.hielosgm.usecase.organization.createsite;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.value.RequesterValue;

/**
 * FR-ORG-003: the data to create a site.
 *
 * @param requester the requester of the session
 * @param key the idempotency key of the attempt (NFR-DATA-003)
 * @param name the name as the user wrote it; the use case checks it after the permission
 */
public record CreateSiteCommand(RequesterValue requester, IdempotencyKeyValue key, String name) {

    /**
     * Requires the requester and the key.
     */
    public CreateSiteCommand {
        if (requester == null || key == null) {
            throw new IllegalArgumentException("The requester and the idempotency key are required");
        }
    }
}
