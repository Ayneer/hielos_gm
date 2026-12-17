package co.hielosgm.model.access.value;

import co.hielosgm.model.access.value.utils.HashUtils;

/**
 * FR-ACC-001: the secret of a session, as it goes in the cookie, with its hash (ADR-009).
 *
 * <p>The value only goes to the browser, once, in the session cookie; only the hash is stored. Its text
 * is always masked, so a log or an error message never shows the value or the hash.
 *
 * @param value the secret, only to put it in the cookie
 * @param hash its SHA-256 hash in lower-case hexadecimal, the only part that is stored
 */
public record SessionTokenValue(String value, String hash) {

    private static final String MASK = "***";

    /**
     * Keeps a generated token and its hash.
     *
     * @throws IllegalArgumentException if the value is missing or the hash is not a SHA-256 hash
     */
    public SessionTokenValue {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A session token cannot be missing or empty");
        }
        if (!HashUtils.isSha256Hex(hash)) {
            throw new IllegalArgumentException("The hash of a session token is SHA-256 in hexadecimal");
        }
    }

    /**
     * Wraps a generated token and its SHA-256 hash in lower-case hexadecimal.
     *
     * @throws IllegalArgumentException if the value is missing or the hash is not a SHA-256 hash
     */
    public static SessionTokenValue of(String value, String hash) {
        return new SessionTokenValue(value, hash);
    }

    @Override
    public String toString() {
        return MASK;
    }
}
