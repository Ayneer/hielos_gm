package co.hielosgm.model.access.value;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * FR-ACC-009: the email address of a user, with which the user signs in and receives the password
 * links.
 *
 * <p>It is kept without surrounding spaces and in lower case, so two spellings of the same address
 * are the same address.
 *
 * @param value the address, normalized
 */
public record EmailAddressValue(String value) {

    /** Longest address that can be delivered (RFC 5321). */
    public static final int MAX_LENGTH = 254;

    private static final Pattern FORMAT = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    /**
     * Normalizes the address and rejects one that is missing, too long or without the form
     * {@code name@domain.tld}.
     */
    public EmailAddressValue {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("An email address is required");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("An email address has at most " + MAX_LENGTH + " characters");
        }
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("The email address must have the form name@domain.tld");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
