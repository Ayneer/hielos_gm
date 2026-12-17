package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.Session;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: the sessions of the users, kept only by the hash of their token (ADR-009). FR-ACC-003:
 * finds a session by that hash and closes sessions.
 */
public interface SessionRepository {

    /**
     * Saves a new session and returns it with the id that the database gave it.
     */
    Mono<Session> create(Session session);

    /**
     * FR-ACC-003: returns the session whose token has the given SHA-256 hash, open or not, or nothing if
     * there is none.
     */
    Mono<Session> findByTokenHash(String tokenHash);

    /**
     * FR-ACC-003: closes at the given moment the session whose token has the given hash, only if it is
     * still open; a closed or unknown session does not change.
     */
    Mono<Void> revokeIfOpen(String tokenHash, Instant at);

    /**
     * FR-ACC-003: closes at the given moment every open session of the user.
     */
    Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at);
}
