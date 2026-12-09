package co.hielosgm.idempotency.model;

import java.util.UUID;

/**
 * NFR-DATA-003: the key that the frontend sends in the header {@code Idempotency-Key} with every
 * attempt to save. Every retry of the same attempt sends the same key.
 *
 * @param value the key, a UUID
 */
public record IdempotencyKey(UUID value) {

    /** Name of the HTTP header that carries the key. */
    public static final String HEADER = "Idempotency-Key";

    /**
     * Rejects a missing key.
     */
    public IdempotencyKey {
        if (value == null) {
            throw new IllegalArgumentException("The idempotency key is required");
        }
    }
}
