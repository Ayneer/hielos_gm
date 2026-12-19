package co.hielosgm.model.shared.enums;

/**
 * NFR-UX-001: stable code of an error that the API answers (ADR-005).
 *
 * <p>Codes are English identifiers and never change once published: the interface uses them to decide
 * what to do and shows the Spanish detail of the answer. The OpenAPI schema {@code ErrorCode} lists the
 * same values. Each business rule that a functional requirement adds brings its own code here.
 */
public enum ErrorCode {

    /** The request is malformed: a missing or invalid header, parameter or body. */
    INVALID_REQUEST,

    /** The route or the record does not exist. */
    RESOURCE_NOT_FOUND,

    /** The idempotency key was already used by a different request (NFR-DATA-003). */
    IDEMPOTENCY_KEY_REUSED,

    /** Someone else changed the record since it was read (NFR-DATA-002). */
    CONCURRENT_MODIFICATION,

    /** The password link does not exist or was already used (FR-ACC-002). */
    PASSWORD_LINK_INVALID,

    /** The password link expired (FR-ACC-002). */
    PASSWORD_LINK_EXPIRED,

    /** The new password breaks the password rules (FR-ACC-002). */
    PASSWORD_TOO_WEAK,

    /** The email or the password is not correct, or the user cannot sign in (FR-ACC-001). */
    INVALID_CREDENTIALS,

    /** There is no session, or it expired or was closed; the user signs in again (FR-ACC-003). */
    SESSION_INVALID,

    /** The requester may not do this action (FR-ORG-003). */
    ACCESS_DENIED,

    /** The name of the site is empty or longer than allowed (FR-ORG-003). */
    SITE_NAME_INVALID,

    /** Another site of the organization already has this name (FR-ORG-003). */
    SITE_NAME_TAKEN,
    /** The request on the records of a site does not name the active site (FR-ORG-002). */
    ACTIVE_SITE_REQUIRED,
    /** The name of the storage location is empty or longer than allowed (FR-ORG-002). */
    STORAGE_LOCATION_NAME_INVALID,
    /** The capacity of the storage location is missing, not positive, too precise or too large (FR-ORG-002). */
    STORAGE_CAPACITY_INVALID,
    /** The unit of the storage location is missing, of another organization or disabled (FR-CAT-004). */
    STORAGE_UNIT_INVALID,
    /** The name of the measurement unit is empty or longer than allowed (FR-CAT-004). */
    MEASUREMENT_UNIT_NAME_INVALID,
    /** The symbol of the measurement unit is empty or longer than allowed (FR-CAT-004). */
    MEASUREMENT_UNIT_SYMBOL_INVALID,
    /** Another measurement unit of the organization already has this name (FR-CAT-004). */
    MEASUREMENT_UNIT_NAME_TAKEN,
    /** Another measurement unit of the organization already has this symbol (FR-CAT-004). */
    MEASUREMENT_UNIT_SYMBOL_TAKEN,
    /** A record uses the measurement unit, so it is not deleted (FR-CAT-004). */
    MEASUREMENT_UNIT_IN_USE,

    /** An unexpected error; the details are only in the log. */
    INTERNAL_ERROR
}
