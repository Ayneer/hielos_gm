package co.hielosgm.usecase.organization.listvisiblesites;

import co.hielosgm.model.shared.value.RequesterValue;

/**
 * FR-ORG-002: who asks for the sites that it may choose as active site.
 *
 * @param requester the user of the session, with its roles
 */
public record ListVisibleSitesQuery(RequesterValue requester) {

    /**
     * Requires the requester.
     */
    public ListVisibleSitesQuery {
        if (requester == null) {
            throw new IllegalArgumentException("The requester is required");
        }
    }
}
