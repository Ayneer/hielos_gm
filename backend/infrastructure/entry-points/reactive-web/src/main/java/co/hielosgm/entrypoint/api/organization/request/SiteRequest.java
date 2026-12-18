package co.hielosgm.entrypoint.api.organization.request;

/**
 * FR-ORG-003: body of the request to create a site (OpenAPI {@code SiteRequest}).
 *
 * @param name the name as the user wrote it
 */
public record SiteRequest(String name) {
}
