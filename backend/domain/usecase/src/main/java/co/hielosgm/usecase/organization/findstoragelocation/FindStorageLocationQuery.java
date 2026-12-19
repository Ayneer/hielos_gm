package co.hielosgm.usecase.organization.findstoragelocation;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-002: who asks for one storage location, from which active site.
 *
 * @param requester the requester of the session
 * @param siteId the active site of the request; the use case checks it
 * @param storageLocationId the storage location that is asked for
 */
public record FindStorageLocationQuery(RequesterValue requester, UUID siteId, UUID storageLocationId) {

    /**
     * Requires the requester and the storage location.
     */
    public FindStorageLocationQuery {
        if (requester == null || storageLocationId == null) {
            throw new IllegalArgumentException("The requester and the storage location are required");
        }
    }
}
