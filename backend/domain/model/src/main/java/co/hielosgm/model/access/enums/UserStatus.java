package co.hielosgm.model.access.enums;

/**
 * FR-ACC-009: the state of a user.
 */
public enum UserStatus {

    /** The user exists but has not created a password yet, so the user cannot sign in. */
    PENDING_PASSWORD,

    /** The user has a password and can sign in (FR-ACC-002, FR-ACC-001). */
    ACTIVE
}
