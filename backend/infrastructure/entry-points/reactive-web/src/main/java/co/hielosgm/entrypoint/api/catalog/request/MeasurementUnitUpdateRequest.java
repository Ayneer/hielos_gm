package co.hielosgm.entrypoint.api.catalog.request;

/**
 * FR-CAT-004: body of the request to edit, disable or enable a measurement unit (OpenAPI
 * {@code MeasurementUnitUpdateRequest}).
 *
 * @param name the new name as the user wrote it
 * @param symbol the new symbol as the user wrote it
 * @param status the new state, {@code ACTIVE} or {@code INACTIVE}; required
 * @param version the version of the unit that the user read; required and never negative
 */
public record MeasurementUnitUpdateRequest(String name, String symbol, String status, Long version) {
}
