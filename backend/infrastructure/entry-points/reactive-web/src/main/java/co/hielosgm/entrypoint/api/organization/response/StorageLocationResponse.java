package co.hielosgm.entrypoint.api.organization.response;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.usecase.organization.createstoragelocation.CreateStorageLocationResult;
import java.util.UUID;

/**
 * FR-ORG-002: body of a storage location (OpenAPI {@code StorageLocationResponse}), with its site and
 * the capacity as a decimal string with 3 decimals. FR-CAT-004: with its measurement unit, to show it
 * next to the capacity.
 *
 * @param id the id of the storage location
 * @param siteId the site where it is
 * @param name the name of the storage location
 * @param unit the measurement unit of its capacity
 * @param capacity how much it holds, as a decimal string
 * @param status the state of the storage location
 * @param version the version for the optimistic lock
 */
public record StorageLocationResponse(UUID id, UUID siteId, String name, UnitData unit, String capacity,
        String status, long version) {

    /**
     * Builds the body of a saved storage location and its unit.
     */
    public static StorageLocationResponse from(StorageLocation location, MeasurementUnit unit) {
        return new StorageLocationResponse(location.id(), location.siteId(), location.name().value(),
                new UnitData(unit.id(), unit.name().value(), unit.symbol().value()),
                location.capacity().value().toPlainString(), location.status().name(), location.version());
    }

    /**
     * Builds the body of a created storage location.
     */
    public static StorageLocationResponse from(CreateStorageLocationResult location) {
        return new StorageLocationResponse(location.id(), location.siteId(), location.name(),
                new UnitData(location.unitId(), location.unitName(), location.unitSymbol()),
                location.capacity().toPlainString(), location.status().name(), location.version());
    }

    /**
     * The measurement unit of a storage location (OpenAPI {@code MeasurementUnitSummary}).
     *
     * @param id the id of the unit
     * @param name the name of the unit
     * @param symbol the symbol of the unit
     */
    public record UnitData(UUID id, String name, String symbol) {
    }
}
