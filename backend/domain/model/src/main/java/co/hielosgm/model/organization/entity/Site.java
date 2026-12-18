package co.hielosgm.model.organization.entity;

import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.value.SiteNameValue;
import java.util.UUID;

/**
 * FR-ORG-003: a site of the organization. Each operation and balance belongs to one site (SPEC); only
 * the administrator creates and edits them.
 *
 * @param id the identifier that the database gave it; {@code null} while the site is not saved
 * @param organizationId the organization of the site
 * @param name the name of the site, unique in the organization
 * @param status the state of the site
 * @param version the version for the optimistic lock (ADR-001, section 4); it grows by one with each change
 */
public record Site(UUID id, UUID organizationId, SiteNameValue name, SiteStatus status, long version) {

    /**
     * Rejects an incomplete site or a negative version.
     */
    public Site {
        if (organizationId == null || name == null || status == null) {
            throw new IllegalArgumentException("The organization, the name and the state of a site are required");
        }
        if (version < 0) {
            throw new IllegalArgumentException("The version of a site is never negative");
        }
    }

    /**
     * Returns a new active site of the organization, not saved yet.
     */
    public static Site create(UUID organizationId, SiteNameValue name) {
        return new Site(null, organizationId, name, SiteStatus.ACTIVE, 0);
    }

    /**
     * Returns this site with another name and the version that the editor read, which the repository
     * checks when saving.
     */
    public Site rename(SiteNameValue newName, long readVersion) {
        return new Site(id, organizationId, newName, status, readVersion);
    }
}
