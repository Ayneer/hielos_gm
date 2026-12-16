package co.hielosgm.model.access.value;

import java.util.HexFormat;

/**
 * FR-ACC-009: the secret of a password link, as it goes in the link, with its hash.
 *
 * <p>The value is only put in the link that is sent to the user; only the hash is stored. Its text is
 * always masked, so a log or an error message never shows the value.
 *
 * @param value the secret, only to put it in the link
 * @param hash its SHA-256 hash in lower-case hexadecimal, the only part that is stored
 */
public record PasswordLinkTokenValue(String value, String hash) {

    /** Characters of a SHA-256 hash in hexadecimal. */
    public static final int HASH_LENGTH = 64;

    /** Path of the frontend page where the user creates the password; the token goes as a parameter. */
    public static final String CREATE_PASSWORD_PATH = "/auth/create-password?token=";

    /** Path of the frontend page where the user sets a new password (FR-ACC-002). */
    public static final String RESET_PASSWORD_PATH = "/auth/reset-password?token=";

    private static final String MASK = "***";

    /**
     * Keeps a generated token and its hash.
     *
     * @throws IllegalArgumentException if the value is missing or the hash is not a SHA-256 hash
     */
    public PasswordLinkTokenValue {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A password link token cannot be missing or empty");
        }
        if (!isHash(hash)) {
            throw new IllegalArgumentException("The hash of a password link token is SHA-256 in hexadecimal");
        }
    }

    /**
     * Wraps a generated token and its SHA-256 hash in lower-case hexadecimal.
     *
     * @throws IllegalArgumentException if the value is missing or the hash is not a SHA-256 hash
     */
    public static PasswordLinkTokenValue of(String value, String hash) {
        return new PasswordLinkTokenValue(value, hash);
    }

    /**
     * Returns the link that the user opens to create the password, on the public address of the
     * application.
     */
    public String buildCreatePasswordLink(PublicUrlValue publicUrl) {
        return publicUrl.buildLink(CREATE_PASSWORD_PATH + value);
    }

    /**
     * FR-ACC-002: returns the link that the user opens to set a new password, on the public address of
     * the application.
     */
    public String buildResetPasswordLink(PublicUrlValue publicUrl) {
        return publicUrl.buildLink(RESET_PASSWORD_PATH + value);
    }

    /**
     * Tells whether the text is a SHA-256 hash in lower-case hexadecimal.
     */
    public static boolean isHash(String text) {
        return text != null && text.length() == HASH_LENGTH && text.equals(text.toLowerCase())
                && text.chars().allMatch(HexFormat::isHexDigit);
    }

    @Override
    public String toString() {
        return MASK;
    }
}
