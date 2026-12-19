package co.hielosgm.usecase.catalog.deletemeasurementunit;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-CAT-004: who deletes which measurement unit.
 *
 * @param requester the requester of the session
 * @param unitId the unit to delete
 */
public record DeleteMeasurementUnitCommand(RequesterValue requester, UUID unitId) {

    /**
     * Requires the requester and the unit.
     */
    public DeleteMeasurementUnitCommand {
        if (requester == null || unitId == null) {
            throw new IllegalArgumentException("The requester and the unit are required");
        }
    }
}
