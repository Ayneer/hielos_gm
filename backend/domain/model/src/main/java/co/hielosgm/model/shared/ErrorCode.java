package co.hielosgm.model.shared;

/**
 * NFR-UX-001: stable code of an error that the API answers and the interface translates (ADR-005).
 *
 * <p>Codes are English identifiers and never change once published: the interface shows its own
 * Spanish text for each one. The OpenAPI schema {@code ErrorCode} lists the same values. Each business
 * rule that a functional requirement adds brings its own code here.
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

    /** An unexpected error; the details are only in the log. */
    INTERNAL_ERROR
}
