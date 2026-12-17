package co.hielosgm.model.access.value.utils;

import java.util.HexFormat;
import java.util.Locale;

/**
 * FR-ACC-009, FR-ACC-001: checks on the hashes with which the secrets of the access module are stored.
 *
 * <p>The tokens of the password links (ADR-006) and of the sessions (ADR-009) are only stored as their
 * SHA-256 hash in lower-case hexadecimal; the values and entities that keep one use this check.
 */
public final class HashUtils {

    /** Characters of a SHA-256 hash in hexadecimal. */
    public static final int SHA_256_HEX_LENGTH = 64;

    private HashUtils() {
    }

    /**
     * Tells whether the text is a SHA-256 hash in lower-case hexadecimal.
     */
    public static boolean isSha256Hex(String text) {
        return text != null && text.length() == SHA_256_HEX_LENGTH && text.equals(text.toLowerCase(Locale.ROOT))
                && text.chars().allMatch(HexFormat::isHexDigit);
    }
}
