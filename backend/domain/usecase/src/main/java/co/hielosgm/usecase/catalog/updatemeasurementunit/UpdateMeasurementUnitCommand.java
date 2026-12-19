package co.hielosgm.usecase.catalog.updatemeasurementunit;

import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-CAT-004: the new name, symbol and state of a measurement unit.
 *
 * @param requester the requester of the session
 * @param unitId the unit to edit
 * @param name the name as the user wrote it; the use case checks it
 * @param symbol the symbol as the user wrote it; the use case checks it
 * @param status the new state: {@code INACTIVE} disables the unit and {@code ACTIVE} enables it again
 * @param version the version of the unit that the user read
 */
public record UpdateMeasurementUnitCommand(RequesterValue requester, UUID unitId, String name, String symbol,
        MeasurementUnitStatus status, long version) {

    /**
     * Requires the requester, the unit and the state.
     */
    public UpdateMeasurementUnitCommand {
        if (requester == null || unitId == null || status == null) {
            throw new IllegalArgumentException("The requester, the unit and the state are required");
        }
    }
}
