package co.hielosgm.model.access.enums;

/**
 * FR-ACC-009: where a role applies.
 */
public enum RoleScope {

    /** The whole organization, including future sites; only the administrator role has it. */
    ORGANIZATION,

    /** One site; the additional roles have it (FR-ACC-006). */
    SITE
}
