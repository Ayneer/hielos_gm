package co.hielosgm.usecase.organization.createstoragelocation;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.enums.InventoryUnit;
import co.hielosgm.model.organization.enums.StorageLocationStatus;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * FR-ORG-002: the storage location that was created. It is also the result that a retry with the same
 * key gets back (NFR-DATA-003), so it only holds plain fields.
 *
 * @param id the id of the storage location
 * @param siteId the site where it is
 * @param name the name of the storage location
 * @param inventoryUnit the unit of its capacity
 * @param capacity how much it holds, with 3 decimals
 * @param status the state of the storage location
 * @param version the version of the storage location
 */
public record CreateStorageLocationResult(UUID id, UUID siteId, String name, InventoryUnit inventoryUnit,
        BigDecimal capacity, StorageLocationStatus status, long version) {

    /**
     * Returns the result of the saved storage location.
     */
    public static CreateStorageLocationResult from(StorageLocation location) {
        return new CreateStorageLocationResult(location.id(), location.siteId(), location.name().value(),
                location.inventoryUnit(), location.capacity().value(), location.status(), location.version());
    }
}
