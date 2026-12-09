package co.hielosgm.idempotency.model;

/**
 * NFR-DATA-003: a request arrived with a key that a different request already used, in the same
 * organization. Nothing of the new request is saved. Its stable error code belongs to NFR-UX-001.
 */
public class IdempotencyKeyReusedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the given key.
     */
    public IdempotencyKeyReusedException(IdempotencyKey key) {
        super("The idempotency key " + key.value() + " was already used by a different request");
    }
}
