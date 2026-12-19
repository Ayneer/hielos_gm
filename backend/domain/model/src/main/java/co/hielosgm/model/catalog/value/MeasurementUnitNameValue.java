package co.hielosgm.model.catalog.value;

import co.hielosgm.model.catalog.exception.MeasurementUnitNameInvalidException;

/**
 * FR-CAT-004: the name of a measurement unit, such as "Kilogramo", without the spaces around it and of
 * up to {@value #MAX_LENGTH} characters. It is unique in the organization without regard to capital
 * letters; the database keeps that rule.
 *
 * @param value the name as it is saved and shown
 */
public record MeasurementUnitNameValue(String value) {

    /** Longest name, the length of the column {@code catalog.measurement_unit.name}. */
    public static final int MAX_LENGTH = 50;

    /**
     * Removes the spaces around the name and rejects an empty or too long one.
     *
     * @throws MeasurementUnitNameInvalidException if the name is missing, blank or too long
     */
    public MeasurementUnitNameValue {
        if (value == null || value.isBlank() || value.strip().length() > MAX_LENGTH) {
            throw new MeasurementUnitNameInvalidException();
        }
        value = value.strip();
    }
}
