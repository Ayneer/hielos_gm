package co.hielosgm.usecase.organization.findsite;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.UUID;

/**
 * FR-ORG-002: who asks and the active site that the request names (ADR-011).
 *
 * @param requester the requester of the session
 * @param siteId the active site of the request; {@code null} if the request does not name it
 */
public record FindSiteQuery(RequesterValue requester, UUID siteId) {

    /**
     * Requires the requester; the use case decides what a missing site means.
     */
    public FindSiteQuery {
        if (requester == null) {
            throw new IllegalArgumentException("The requester is required");
        }
    }
}
