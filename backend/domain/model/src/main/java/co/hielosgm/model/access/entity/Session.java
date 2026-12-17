package co.hielosgm.model.access.entity;

import co.hielosgm.model.access.value.SessionTokenValue;
import co.hielosgm.model.access.value.utils.HashUtils;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * FR-ACC-001: the session that a user opens by signing in (ADR-009).
 *
 * <p>Only the SHA-256 hash of its token is kept; the token itself only goes to the browser, in the
 * session cookie. It lasts {@link #VALIDITY} from the sign-in, with no renewal while it is used. Closing
 * it fills {@code revokedAt}, and from then on it no longer works (FR-ACC-003).
 *
 * @param id the identifier that the database gave it; {@code null} while the session is not saved
 * @param userId the user who signed in
 * @param tokenHash the SHA-256 hash of the token, in hexadecimal
 * @param createdAt when the user signed in
 * @param expiresAt when the session stops working
 * @param revokedAt when the session was closed; {@code null} while it is open
 */
public record Session(UUID id, UUID userId, String tokenHash, Instant createdAt, Instant expiresAt,
        Instant revokedAt) {

    /** How long a session works after the sign-in: the 24 hours of SPEC. */
    public static final Duration VALIDITY = Duration.ofHours(24);

    /**
     * Rejects an incomplete session, one whose hash is not a SHA-256 hash, and one that expires before
     * it starts.
     */
    public Session {
        if (userId == null || createdAt == null || expiresAt == null) {
            throw new IllegalArgumentException("The user, the creation and the expiry of a session are required");
        }
        if (!HashUtils.isSha256Hex(tokenHash)) {
            throw new IllegalArgumentException("A session keeps only the SHA-256 hash of its token");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("A session expires after it is created");
        }
    }

    /**
     * Returns a new, open session for the user, valid for {@link #VALIDITY} from the given moment.
     *
     * @throws IllegalArgumentException if the user, the token or the moment is missing
     */
    public static Session openFor(UUID userId, SessionTokenValue token, Instant openedAt) {
        if (token == null || openedAt == null) {
            throw new IllegalArgumentException("The token and the moment of a sign-in are required");
        }
        return new Session(null, userId, token.hash(), openedAt, openedAt.plus(VALIDITY), null);
    }

    /**
     * FR-ACC-003: tells whether the session still works at the given moment: it is open and has not
     * reached its expiry.
     *
     * @throws IllegalArgumentException if the moment is missing
     */
    public boolean isActiveAt(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("The moment to check a session is required");
        }
        return revokedAt == null && now.isBefore(expiresAt);
    }
}
