package co.hielosgm.usecase.catalog.findmeasurementunit;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-CAT-004: who asks for which measurement unit.
 *
 * @param requester the requester of the session
 * @param unitId the unit to read
 */
public record FindMeasurementUnitQuery(RequesterValue requester, UUID unitId) {

    /**
     * Requires the requester and the unit.
     */
    public FindMeasurementUnitQuery {
        if (requester == null || unitId == null) {
            throw new IllegalArgumentException("The requester and the unit are required");
        }
    }
}
