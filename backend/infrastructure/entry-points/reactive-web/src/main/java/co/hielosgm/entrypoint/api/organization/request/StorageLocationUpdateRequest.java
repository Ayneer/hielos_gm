package co.hielosgm.entrypoint.api.organization.request;

/**
 * FR-ORG-002: body of the request to edit a storage location of the active site (OpenAPI
 * {@code StorageLocationUpdateRequest}).
 *
 * @param name the new name as the user wrote it
 * @param capacity the new capacity in kg as a decimal string
 * @param version the version of the storage location that the user read; required and never negative
 */
public record StorageLocationUpdateRequest(String name, String capacity, Long version) {
}
