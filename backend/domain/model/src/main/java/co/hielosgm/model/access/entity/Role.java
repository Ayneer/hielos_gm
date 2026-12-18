package co.hielosgm.model.access.entity;

import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import java.util.UUID;

/**
 * FR-ACC-009: a role of the organization, which groups permissions (FR-ACC-005).
 *
 * @param id the identifier that the database gave it; {@code null} while the role is not saved
 * @param organizationId the organization of the role
 * @param name the name of the role
 * @param scope where the role applies
 */
public record Role(UUID id, UUID organizationId, String name, RoleScope scope) {

    /** Name of the role that the installation creates, with the whole organization as scope. */
    public static final String ADMINISTRATOR = RoleAssignmentValue.ADMINISTRATOR;

    /**
     * Rejects an incomplete role.
     */
    public Role {
        if (organizationId == null || scope == null) {
            throw new IllegalArgumentException("The organization and the scope of a role are required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("The name of a role is required");
        }
    }

    /**
     * Returns the administrator role of the organization, not saved yet.
     */
    public static Role administrator(UUID organizationId) {
        return new Role(null, organizationId, ADMINISTRATOR, RoleScope.ORGANIZATION);
    }
}
