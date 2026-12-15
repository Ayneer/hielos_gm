package co.hielosgm.model.organization.entity;

import java.util.UUID;

/**
 * FR-ACC-009: the organization that groups the users, sites and operations of the business.
 *
 * <p>The installation creates it without a name; the name is part of the business profile, which is
 * completed later (FR-ORG-004).
 *
 * @param id the identifier that the database gave it
 * @param name the name of the business; {@code null} until the profile is completed
 */
public record Organization(UUID id, String name) {

    /**
     * Rejects an organization without id, or with a name that has no text.
     */
    public Organization {
        if (id == null) {
            throw new IllegalArgumentException("The organization id is required");
        }
        if (name != null && name.isBlank()) {
            throw new IllegalArgumentException("The organization name must have text when it is given");
        }
    }
}
