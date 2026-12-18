package co.hielosgm.usecase.organization.renamesite;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-003: the new name of a site.
 *
 * @param requester the requester of the session
 * @param siteId the site to edit
 * @param name the name as the user wrote it; the use case checks it after the permission
 * @param version the version of the site that the user read
 */
public record RenameSiteCommand(RequesterValue requester, UUID siteId, String name, long version) {

    /**
     * Requires the requester and the site.
     */
    public RenameSiteCommand {
        if (requester == null || siteId == null) {
            throw new IllegalArgumentException("The requester and the site are required");
        }
    }
}
