package co.hielosgm.usecase.organization.listsites;

import co.hielosgm.model.shared.value.RequesterValue;

/**
 * FR-ORG-003: who asks for the sites of the organization.
 *
 * @param requester the requester of the session
 */
public record ListSitesQuery(RequesterValue requester) {

    /**
     * Requires the requester.
     */
    public ListSitesQuery {
        if (requester == null) {
            throw new IllegalArgumentException("The requester is required");
        }
    }
}
