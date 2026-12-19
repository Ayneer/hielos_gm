package co.hielosgm.entrypoint.api.organization.request;

/**
 * FR-ORG-002: body of the request to create a storage location in the active site (OpenAPI
 * {@code StorageLocationRequest}).
 *
 * @param name the name as the user wrote it
 * @param inventoryUnit the code of the unit of the storage location, for example {@code KG}
 * @param capacity the capacity in that unit as a decimal string
 */
public record StorageLocationRequest(String name, String inventoryUnit, String capacity) {
}
