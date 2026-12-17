package co.hielosgm.model.access.value;

import co.hielosgm.model.access.enums.RoleScope;
import java.util.UUID;

/**
 * FR-ACC-001: an active role of a user, which tells the functions that the user reaches after signing
 * in: for the whole organization, or for one site (FR-ACC-006).
 *
 * @param roleName the name of the role, for example {@code ADMINISTRATOR}
 * @param scope where the role applies
 * @param siteId the site of the role; {@code null} for a role of the whole organization
 */
public record RoleAssignmentValue(String roleName, RoleScope scope, UUID siteId) {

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
