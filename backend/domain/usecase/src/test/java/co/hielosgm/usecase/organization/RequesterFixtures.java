package co.hielosgm.usecase.organization;

import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import java.util.List;
import java.util.UUID;

/**
 * FR-ORG-003: requesters with the roles that the tests of the organization module need.
 */
public final class RequesterFixtures {

    private static final UUID SITE = UUID.fromString("00000000-0000-0000-0000-0000000000d9");

    private RequesterFixtures() {
    }

    /**
     * A requester with the role {@code ADMINISTRATOR} of the whole organization.
     */
    public static RequesterValue administrator(UUID userId, UUID organizationId) {
        return new RequesterValue(userId, organizationId, List.of(
                new RoleAssignmentValue(RoleAssignmentValue.ADMINISTRATOR, RoleScope.ORGANIZATION, null)));
    }

    /**
     * A requester with only the role {@code SELLER} of one site.
     */
    public static RequesterValue seller(UUID userId, UUID organizationId) {
        return new RequesterValue(userId, organizationId, List.of(
                new RoleAssignmentValue("SELLER", RoleScope.SITE, SITE)));
    }

    /**
     * FR-ORG-002: a requester with only the role {@code SELLER} of the given site.
     */
    public static RequesterValue sellerOf(UUID userId, UUID organizationId, UUID siteId) {
        return new RequesterValue(userId, organizationId, List.of(
                new RoleAssignmentValue("SELLER", RoleScope.SITE, siteId)));
    }
}
