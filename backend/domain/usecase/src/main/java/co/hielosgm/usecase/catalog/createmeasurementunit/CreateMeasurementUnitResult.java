package co.hielosgm.usecase.catalog.createmeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import java.util.UUID;

/**
 * FR-CAT-004: the measurement unit that was created. It is also the result that a retry with the same
 * key gets back (NFR-DATA-003), so it only holds plain fields.
 *
 * @param id the id of the unit
 * @param name the name of the unit
 * @param symbol the symbol of the unit
 * @param status the state of the unit
 * @param version the version of the unit
 */
public record CreateMeasurementUnitResult(UUID id, String name, String symbol, MeasurementUnitStatus status,
        long version) {

    /**
     * Returns the result of the saved unit.
     */
    public static CreateMeasurementUnitResult from(MeasurementUnit unit) {
        return new CreateMeasurementUnitResult(unit.id(), unit.name().value(), unit.symbol().value(), unit.status(),
                unit.version());
    }
}
