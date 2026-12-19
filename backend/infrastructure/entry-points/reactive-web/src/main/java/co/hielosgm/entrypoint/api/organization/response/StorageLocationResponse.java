package co.hielosgm.entrypoint.api.organization.response;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationResult;
import java.util.UUID;

/**
 * FR-ORG-002: body of a storage location (OpenAPI {@code StorageLocationResponse}), with its site and
 * the capacity as a decimal string with 3 decimals.
 *
 * @param id the id of the storage location
 * @param siteId the site where it is
 * @param name the name of the storage location
 * @param inventoryUnit the unit of its capacity
 * @param capacity how much it holds, as a decimal string
 * @param status the state of the storage location
 * @param version the version for the optimistic lock
 */
public record StorageLocationResponse(UUID id, UUID siteId, String name, String inventoryUnit, String capacity,
        String status, long version) {

    /**
     * Builds the body of a saved storage location.
     */
    public static StorageLocationResponse from(StorageLocation location) {
        return new StorageLocationResponse(location.id(), location.siteId(), location.name().value(),
                location.inventoryUnit().name(), location.capacity().value().toPlainString(),
                location.status().name(), location.version());
    }

    /**
     * Builds the body of a created storage location.
     */
    public static StorageLocationResponse from(CreateStorageLocationResult location) {
        return new StorageLocationResponse(location.id(), location.siteId(), location.name(),
                location.inventoryUnit().name(), location.capacity().toPlainString(), location.status().name(),
                location.version());
    }
}
