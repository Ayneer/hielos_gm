package co.hielosgm.model.shared.value;

import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import java.util.List;
import java.util.UUID;

/**
 * FR-ORG-003: who makes a request and which roles the session gives, as the session tells it (ADR-009).
 *
 * <p>The access module builds it from the session and leaves it in the request without judging the
 * roles; the handlers of any module pass it to their use cases, and each use case decides which role it
 * needs. It lives in {@code shared} so that no module needs the access module to know who asks.
 * FR-ACC-007 adds the permissions of the requester. FR-ORG-002: it also tells which sites the
 * requester sees ({@link #canSee(UUID)}).
 *
 * @param userId the user who signed in
 * @param organizationId the organization of the user
 * @param roles the active roles of the user; a copy that does not change
 */
public record RequesterValue(UUID userId, UUID organizationId, List<RoleAssignmentValue> roles) {

    /**
     * Requires the user, the organization and the roles, and keeps a copy of the roles.
     */
    public RequesterValue {
        if (userId == null || organizationId == null || roles == null) {
            throw new IllegalArgumentException("A requester needs its user, its organization and its roles");
        }
        roles = List.copyOf(roles);
    }

    /**
     * Tells whether the requester has a role of the whole organization.
     *
     * @param roleName the name of the role, for example {@link RoleAssignmentValue#ADMINISTRATOR}
     * @return {@code true} if one of the roles has that name and the organization as scope
     */
    public boolean hasOrganizationRole(String roleName) {
        return roles.stream()
                .anyMatch(role -> role.scope() == RoleScope.ORGANIZATION && role.roleName().equals(roleName));
    }

    /**
     * Lets go on only a requester with a role of the whole organization.
     *
     * @param roleName the name of the role that the use case needs
     * @return this requester
     * @throws AccessDeniedException if the requester does not have that role
     */
    public RequesterValue requireOrganizationRole(String roleName) {
        if (!hasOrganizationRole(roleName)) {
            throw new AccessDeniedException();
        }
        return this;
    }

    /**
     * FR-ORG-002: tells whether the requester sees the site. A role of the whole organization (today
     * only the administrator) sees every site of the organization, also the ones created later; a role
     * of a site sees only that site (SPEC). That the site belongs to the organization is checked by the
     * module {@code organization}.
     *
     * @param siteId the site; {@code null} is never seen
     * @return {@code true} if one of the roles reaches the site
     */
    public boolean canSee(UUID siteId) {
        return siteId != null && roles.stream()
                .anyMatch(role -> role.scope() == RoleScope.ORGANIZATION || siteId.equals(role.siteId()));
    }
}
