package co.hielosgm.usecase.catalog.listmeasurementunits;

import co.hielosgm.model.shared.value.RequesterValue;

/**
 * FR-CAT-004: who asks for the measurement units of the organization.
 *
 * @param requester the requester of the session
 */
public record ListMeasurementUnitsQuery(RequesterValue requester) {

    /**
     * Requires the requester.
     */
    public ListMeasurementUnitsQuery {
        if (requester == null) {
            throw new IllegalArgumentException("The requester is required");
        }
    }
}
