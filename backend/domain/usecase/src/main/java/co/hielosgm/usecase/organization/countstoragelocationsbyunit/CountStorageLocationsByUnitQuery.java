package co.hielosgm.usecase.organization.countstoragelocationsbyunit;

import java.util.UUID;

/**
 * FR-CAT-004: the measurement unit whose storage locations are counted, in every site of the
 * organization.
 *
 * @param organizationId the organization of the unit
 * @param unitId the measurement unit
 */
public record CountStorageLocationsByUnitQuery(UUID organizationId, UUID unitId) {

    /**
     * Requires the organization and the unit.
     */
    public CountStorageLocationsByUnitQuery {
        if (organizationId == null || unitId == null) {
            throw new IllegalArgumentException("The organization and the unit are required");
        }
    }
}
