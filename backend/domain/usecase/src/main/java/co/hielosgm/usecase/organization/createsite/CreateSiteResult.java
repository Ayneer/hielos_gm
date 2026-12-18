package co.hielosgm.usecase.organization.createsite;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import java.util.UUID;

/**
 * FR-ORG-003: the site that was created. It is also the result that a retry with the same key gets
 * back (NFR-DATA-003), so it only holds plain fields.
 *
 * @param id the id of the site
 * @param name the name of the site
 * @param status the state of the site
 * @param version the version of the site
 */
public record CreateSiteResult(UUID id, String name, SiteStatus status, long version) {

    /**
     * Returns the result of the saved site.
     */
    public static CreateSiteResult from(Site site) {
        return new CreateSiteResult(site.id(), site.name().value(), site.status(), site.version());
    }
}
