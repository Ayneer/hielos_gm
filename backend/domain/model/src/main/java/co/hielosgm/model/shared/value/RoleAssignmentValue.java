package co.hielosgm.model.shared.value;

import co.hielosgm.model.shared.enums.RoleScope;
import java.util.UUID;

/**
 * FR-ACC-001: an active role of a user, which tells the functions that the user reaches after signing
 * in: for the whole organization, or for one site (FR-ACC-006).
 *
 * <p>It lives in {@code shared} because the session hands the roles to every module (FR-ORG-003,
 * ADR-009): each module decides which role its use cases need, without depending on the access module.
 *
 * @param roleName the name of the role, for example {@code ADMINISTRATOR}
 * @param scope where the role applies
 * @param siteId the site of the role; {@code null} for a role of the whole organization
 */
public record RoleAssignmentValue(String roleName, RoleScope scope, UUID siteId) {

    /** Name of the role that the installation creates, with the whole organization as scope. */
    public static final String ADMINISTRATOR = "ADMINISTRATOR";

    /**
     * Rejects an incomplete assignment, and a site that does not match the scope.
     */
    public RoleAssignmentValue {
        if (roleName == null || roleName.isBlank() || scope == null) {
            throw new IllegalArgumentException("The name and the scope of an assigned role are required");
        }
        if ((scope == RoleScope.SITE) != (siteId != null)) {
            throw new IllegalArgumentException("Only a role of a site names its site");
        }
    }
}
