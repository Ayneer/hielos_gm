package co.hielosgm.entrypoint.api.catalog.response;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.usecase.catalog.createmeasurementunit.CreateMeasurementUnitResult;
import java.util.UUID;

/**
 * FR-CAT-004: body of a measurement unit (OpenAPI {@code MeasurementUnitResponse}), with the version that
 * the editor sends back.
 *
 * @param id the id of the unit
 * @param name the name of the unit
 * @param symbol the symbol of the unit
 * @param status the state of the unit
 * @param version the version for the optimistic lock
 */
public record MeasurementUnitResponse(UUID id, String name, String symbol, String status, long version) {

    /**
     * Builds the body of a saved unit.
     */
    public static MeasurementUnitResponse from(MeasurementUnit unit) {
        return new MeasurementUnitResponse(unit.id(), unit.name().value(), unit.symbol().value(),
                unit.status().name(), unit.version());
    }

    /**
     * Builds the body of a created unit.
     */
    public static MeasurementUnitResponse from(CreateMeasurementUnitResult unit) {
        return new MeasurementUnitResponse(unit.id(), unit.name(), unit.symbol(), unit.status().name(),
                unit.version());
    }
}
