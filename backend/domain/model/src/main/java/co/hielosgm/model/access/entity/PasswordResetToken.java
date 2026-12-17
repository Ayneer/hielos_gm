package co.hielosgm.model.access.entity;

import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import co.hielosgm.model.access.value.utils.HashUtils;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * FR-ACC-009: a stored password link, by which a user creates the password (also the initial one)
 * or recovers it (FR-ACC-002).
 *
 * <p>Only the hash of its token is kept. It serves once and expires 30 minutes after it is issued.
 *
 * @param userId the user who gets the link
 * @param tokenHash the SHA-256 hash of the token, in hexadecimal
 * @param expiresAt when the link stops working
 * @param usedAt when the link was used; {@code null} while it is not used
 */
public record PasswordResetToken(UUID userId, String tokenHash, Instant expiresAt, Instant usedAt) {

    /** How long a link works after it is issued. */
    public static final Duration VALIDITY = Duration.ofMinutes(30);

    /**
     * Rejects an incomplete link, or one whose hash is not a SHA-256 hash.
     */
    public PasswordResetToken {
        if (userId == null || expiresAt == null) {
            throw new IllegalArgumentException("The user and the expiry of a password link are required");
        }
        if (!HashUtils.isSha256Hex(tokenHash)) {
            throw new IllegalArgumentException("A password link keeps only the SHA-256 hash of its token");
        }
    }

    /**
     * Returns a new, unused link for the user, valid for {@link #VALIDITY} from the given moment.
     */
    public static PasswordResetToken issue(UUID userId, PasswordLinkTokenValue token, Instant issuedAt) {
        if (token == null || issuedAt == null) {
            throw new IllegalArgumentException("The token and the date of a password link are required");
        }
        return new PasswordResetToken(userId, token.hash(), issuedAt.plus(VALIDITY), null);
    }

    /**
     * FR-ACC-002: returns the link used at the given moment. A link serves once and only before it
     * expires; at the very moment of its expiry it no longer serves.
     *
     * @throws PasswordLinkInvalidException if the link was already used, even if it also expired
     * @throws PasswordLinkExpiredException if the link expired
     */
    public PasswordResetToken markUsedIfStillValid(Instant attemptedAt) {
        if (attemptedAt == null) {
            throw new IllegalArgumentException("The moment of use of a password link is required");
        }
        if (usedAt != null) {
            throw new PasswordLinkInvalidException();
        }
        if (!attemptedAt.isBefore(expiresAt)) {
            throw new PasswordLinkExpiredException(expiresAt);
        }
        return new PasswordResetToken(userId, tokenHash, expiresAt, attemptedAt);
    }
}
