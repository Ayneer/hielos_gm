package co.hielosgm.model.access.value;

/**
 * FR-ACC-009: the name of a person who uses the application.
 *
 * @param value the name, without surrounding spaces
 */
public record PersonNameValue(String value) {

    /** Longest name that a person can have. */
    public static final int MAX_LENGTH = 150;

    /**
     * Strips the name and rejects one that is missing or longer than {@link #MAX_LENGTH}.
     */
    public PersonNameValue {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A name is required");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A name has at most " + MAX_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
