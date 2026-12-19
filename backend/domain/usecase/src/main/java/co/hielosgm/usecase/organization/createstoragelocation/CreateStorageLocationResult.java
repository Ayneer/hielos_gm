package co.hielosgm.usecase.organization.createstoragelocation;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.catalog.entity.MeasurementUnit;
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
 * @param unitId the measurement unit of its capacity (FR-CAT-004)
 * @param unitName the name of that unit when it was created
 * @param unitSymbol the symbol of that unit when it was created
 * @param capacity how much it holds, with 3 decimals
 * @param status the state of the storage location
 * @param version the version of the storage location
 */
public record CreateStorageLocationResult(UUID id, UUID siteId, String name, UUID unitId, String unitName,
        String unitSymbol, BigDecimal capacity, StorageLocationStatus status, long version) {

    /**
     * Returns the result of the saved storage location, with its measurement unit.
     */
    public static CreateStorageLocationResult from(StorageLocation location, MeasurementUnit unit) {
        return new CreateStorageLocationResult(location.id(), location.siteId(), location.name().value(),
                unit.id(), unit.name().value(), unit.symbol().value(), location.capacity().value(), location.status(),
                location.version());
    }
}
