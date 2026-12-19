package co.hielosgm.model.catalog.value;

import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolInvalidException;

/**
 * FR-CAT-004: the symbol of a measurement unit, such as "kg", as it is shown next to the quantities:
 * without the spaces around it and of up to {@value #MAX_LENGTH} characters. It is unique in the
 * organization without regard to capital letters; the database keeps that rule.
 *
 * @param value the symbol as it is saved and shown
 */
public record MeasurementUnitSymbolValue(String value) {

    /** Longest symbol, the length of the column {@code catalog.measurement_unit.symbol}. */
    public static final int MAX_LENGTH = 10;

    /**
     * Removes the spaces around the symbol and rejects an empty or too long one.
     *
     * @throws MeasurementUnitSymbolInvalidException if the symbol is missing, blank or too long
     */
    public MeasurementUnitSymbolValue {
        if (value == null || value.isBlank() || value.strip().length() > MAX_LENGTH) {
            throw new MeasurementUnitSymbolInvalidException();
        }
        value = value.strip();
    }
}
