package co.hielosgm.model.access.value;

/**
 * NFR-SEC-001: a password as the user typed it, kept only while it is hashed or checked.
 *
 * <p>Its text is always masked, so a log, an error message or the text of an object that holds it
 * never shows the value. It is never stored: only its hash is (ADR-003).
 *
 * @param value the password exactly as typed, spaces included
 */
public record RawPasswordValue(String value) {

    private static final String MASK = "***";

    /**
     * Keeps a typed password exactly as typed, spaces included.
     *
     * @throws IllegalArgumentException if the password is missing or empty
     */
    public RawPasswordValue {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("A password cannot be missing or empty");
        }
    }

    /**
     * Wraps a typed password. It is kept exactly as typed, spaces included.
     *
     * @throws IllegalArgumentException if the password is missing or empty
     */
    public static RawPasswordValue of(String value) {
        return new RawPasswordValue(value);
    }

    @Override
    public String toString() {
        return MASK;
    }
}
