package co.hielosgm.usecase.organization.liststoragelocations;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-002: who asks for the storage locations, and the active site of the request.
 *
 * @param requester the requester of the session
 * @param siteId the active site of the request; the use case checks it
 */
public record ListStorageLocationsQuery(RequesterValue requester, UUID siteId) {

    /**
     * Requires the requester.
     */
    public ListStorageLocationsQuery {
        if (requester == null) {
            throw new IllegalArgumentException("The requester is required");
        }
    }
}
