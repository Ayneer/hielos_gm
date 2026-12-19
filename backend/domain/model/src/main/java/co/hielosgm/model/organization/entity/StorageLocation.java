package co.hielosgm.model.organization.entity;

import co.hielosgm.model.organization.enums.StorageLocationStatus;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import java.util.UUID;

/**
 * FR-ORG-002: a physical storage location of a site, such as a freezer, with its unit and capacity
 * (StorageLocation of MODELO-LOGICO). It always belongs to one site and is only read from that site.
 * FR-CAT-004: its unit is a measurement unit of the catalog of the organization, referenced by id. The
 * checks against the stored inventory arrive with FR-ORG-001.
 *
 * @param id the identifier that the database gave it; {@code null} while it is not saved
 * @param organizationId the organization of the site
 * @param siteId the site where it is
 * @param name the name of the storage location
 * @param unitId the measurement unit of its inventory and capacity (FR-CAT-004)
 * @param capacity how much it holds, in its unit
 * @param status the state of the storage location
 * @param version the version for the optimistic lock (ADR-001, section 4)
 */
public record StorageLocation(UUID id, UUID organizationId, UUID siteId, StorageLocationNameValue name,
        UUID unitId, StorageCapacityValue capacity, StorageLocationStatus status, long version) {

    /**
     * Rejects an incomplete storage location or a negative version.
     */
    public StorageLocation {
        if (organizationId == null || siteId == null || name == null || unitId == null || capacity == null
                || status == null) {
            throw new IllegalArgumentException(
                    "The organization, the site, the name, the unit, the capacity and the state are required");
        }
        if (version < 0) {
            throw new IllegalArgumentException("The version of a storage location is never negative");
        }
    }

    /**
     * Returns a new active storage location of the site, in the unit that the user chose, not saved yet.
     */
    public static StorageLocation create(UUID organizationId, UUID siteId, StorageLocationNameValue name,
            UUID unitId, StorageCapacityValue capacity) {
        return new StorageLocation(null, organizationId, siteId, name, unitId, capacity,
                StorageLocationStatus.ACTIVE, 0);
    }

    /**
     * Returns this storage location, in the same site, with another name, unit and capacity and the
     * version that the editor read, which the repository checks when saving. Not changing the unit nor
     * lowering the capacity below the stored inventory arrive with FR-ORG-001.
     */
    public StorageLocation change(StorageLocationNameValue newName, UUID newUnitId, StorageCapacityValue newCapacity,
            long readVersion) {
        return new StorageLocation(id, organizationId, siteId, newName, newUnitId, newCapacity, status, readVersion);
    }

    /**
     * Tells whether the storage location already has this name, unit and capacity, so an edit would
     * change nothing.
     */
    public boolean sameData(StorageLocationNameValue otherName, UUID otherUnitId, StorageCapacityValue otherCapacity) {
        return name.equals(otherName) && unitId.equals(otherUnitId) && capacity.equals(otherCapacity);
    }
}
