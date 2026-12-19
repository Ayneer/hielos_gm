package co.hielosgm.entrypoint.api.catalog.request;

/**
 * FR-CAT-004: body of the request to create a measurement unit (OpenAPI {@code MeasurementUnitRequest}).
 *
 * @param name the name as the user wrote it
 * @param symbol the symbol as the user wrote it
 */
public record MeasurementUnitRequest(String name, String symbol) {
}
