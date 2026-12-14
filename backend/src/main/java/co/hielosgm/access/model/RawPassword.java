package co.hielosgm.access.model;

/**
 * NFR-SEC-001: a password as the user typed it, kept only while it is hashed or checked.
 *
 * <p>Its text is always masked, so a log, an error message or the text of an object that holds it
 * never shows the value. It is never stored: only its hash is (ADR-003).
 */
public final class RawPassword {

    private static final String MASK = "***";

    private final String value;

    private RawPassword(String value) {
        this.value = value;
    }

    /**
     * Wraps a typed password. It is kept exactly as typed, spaces included.
     *
     * @throws IllegalArgumentException if the password is missing or empty
     */
    public static RawPassword of(String value) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("A password cannot be missing or empty");
        }
        return new RawPassword(value);
    }

    /**
     * Returns the typed value, only to hash it or check it against a hash.
     */
    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return MASK;
    }
}
