package co.hielosgm.usecase.catalog.reservemeasurementunit;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-CAT-004: who reserves which measurement unit for a record that is going to use it.
 *
 * @param requester the requester of the session
 * @param unitId the unit to reserve
 */
public record ReserveMeasurementUnitQuery(RequesterValue requester, UUID unitId) {

    /**
     * Requires the requester and the unit.
     */
    public ReserveMeasurementUnitQuery {
        if (requester == null || unitId == null) {
            throw new IllegalArgumentException("The requester and the unit are required");
        }
    }
}
