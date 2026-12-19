package co.hielosgm.entrypoint.api.organization.request;

import java.util.UUID;

/**
 * FR-ORG-002: body of the request to edit a storage location of the active site (OpenAPI
 * {@code StorageLocationUpdateRequest}).
 *
 * @param name the new name as the user wrote it
 * @param unitId the measurement unit, the current one or another active one (FR-CAT-004)
 * @param capacity the new capacity in that unit as a decimal string
 * @param version the version of the storage location that the user read; required and never negative
 */
public record StorageLocationUpdateRequest(String name, UUID unitId, String capacity, Long version) {
}
