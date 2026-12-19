package co.hielosgm.usecase.organization.liststoragelocations;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.organization.entity.StorageLocation;

/**
 * FR-ORG-002: one storage location of the active site, with its measurement unit to show next to its
 * capacity.
 *
 * @param location the storage location
 * @param unit its measurement unit (FR-CAT-004), active or disabled
 */
public record ListStorageLocationsResult(StorageLocation location, MeasurementUnit unit) {

    /**
     * Requires the storage location and its unit.
     */
    public ListStorageLocationsResult {
        if (location == null || unit == null) {
            throw new IllegalArgumentException("The storage location and its unit are required");
        }
    }
}
