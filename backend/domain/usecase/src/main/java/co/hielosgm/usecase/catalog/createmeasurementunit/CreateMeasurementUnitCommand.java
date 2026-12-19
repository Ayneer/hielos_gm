package co.hielosgm.usecase.catalog.createmeasurementunit;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.shared.value.RequesterValue;

/**
 * FR-CAT-004: the data to create a measurement unit.
 *
 * @param requester the requester of the session
 * @param key the idempotency key of the attempt (NFR-DATA-003)
 * @param name the name as the user wrote it; the use case checks it after the permission
 * @param symbol the symbol as the user wrote it; the use case checks it after the permission
 */
public record CreateMeasurementUnitCommand(RequesterValue requester, IdempotencyKeyValue key, String name,
        String symbol) {

    /**
     * Requires the requester and the key.
     */
    public CreateMeasurementUnitCommand {
        if (requester == null || key == null) {
            throw new IllegalArgumentException("The requester and the idempotency key are required");
        }
    }
}
