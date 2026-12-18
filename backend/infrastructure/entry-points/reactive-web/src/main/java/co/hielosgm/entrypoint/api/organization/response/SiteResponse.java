package co.hielosgm.entrypoint.api.organization.response;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.usecase.organization.createsite.CreateSiteResult;
import java.util.UUID;

/**
 * FR-ORG-003: body of a site (OpenAPI {@code SiteResponse}), with the version that the editor sends
 * back.
 *
 * @param id the id of the site
 * @param name the name of the site
 * @param status the state of the site
 * @param version the version for the optimistic lock
 */
public record SiteResponse(UUID id, String name, String status, long version) {

    /**
     * Builds the body of a saved site.
     */
    public static SiteResponse from(Site site) {
        return new SiteResponse(site.id(), site.name().value(), site.status().name(), site.version());
    }

    /**
     * Builds the body of a created site.
     */
    public static SiteResponse from(CreateSiteResult site) {
        return new SiteResponse(site.id(), site.name(), site.status().name(), site.version());
    }
}
