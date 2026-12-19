package co.hielosgm.usecase.organization.updatestoragelocation;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-002: the new name and capacity of a storage location of the active site; FR-CAT-004: and its
 * measurement unit.
 *
 * @param requester the requester of the session
 * @param siteId the active site of the request; the use case checks it
 * @param storageLocationId the storage location to edit
 * @param name the name as the user wrote it; the use case checks it
 * @param unitId the measurement unit, the current one or another active one; the use case checks it
 * @param capacity the capacity in that unit as a decimal string; the use case checks it
 * @param version the version of the storage location that the user read
 */
public record UpdateStorageLocationCommand(RequesterValue requester, UUID siteId, UUID storageLocationId,
        String name, UUID unitId, String capacity, long version) {

    /**
     * Requires the requester and the storage location.
     */
    public UpdateStorageLocationCommand {
        if (requester == null || storageLocationId == null) {
            throw new IllegalArgumentException("The requester and the storage location are required");
        }
    }
}
