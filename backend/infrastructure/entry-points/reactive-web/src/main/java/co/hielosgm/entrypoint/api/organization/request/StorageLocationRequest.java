package co.hielosgm.entrypoint.api.organization.request;

import java.util.UUID;

/**
 * FR-ORG-002: body of the request to create a storage location in the active site (OpenAPI
 * {@code StorageLocationRequest}).
 *
 * @param name the name as the user wrote it
 * @param unitId the measurement unit of the storage location (FR-CAT-004); a value that is not a UUID
 *     makes the body unreadable
 * @param capacity the capacity in that unit as a decimal string
 */
public record StorageLocationRequest(String name, UUID unitId, String capacity) {
}
