package co.hielosgm.entrypoint.api.organization.request;

/**
 * FR-ORG-003: body of the request to edit a site (OpenAPI {@code SiteUpdateRequest}).
 *
 * @param name the new name as the user wrote it
 * @param version the version of the site that the user read; {@code null} if it is missing
 */
public record SiteUpdateRequest(String name, Long version) {
}
