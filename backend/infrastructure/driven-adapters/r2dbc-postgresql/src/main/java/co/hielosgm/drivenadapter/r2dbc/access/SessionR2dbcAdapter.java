package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: the sessions in {@code access.session} with R2DBC, kept only by the SHA-256 hash of their
 * token (ADR-009); PostgreSQL gives the id. FR-ACC-003: finds a session by that hash and closes the open
 * ones.
 */
@Component
public class SessionR2dbcAdapter implements SessionRepository {

    private static final String CREATE = "INSERT INTO access.session (user_id, token_hash, created_at, expires_at)"
            + " VALUES (:userId, :tokenHash, :createdAt, :expiresAt) RETURNING id";
    private static final String FIND_BY_HASH = "SELECT id, user_id, token_hash, created_at, expires_at, revoked_at"
            + " FROM access.session WHERE token_hash = :tokenHash";
    // Only an open session is closed, so closing it twice keeps the first moment.
    private static final String REVOKE_IF_OPEN = "UPDATE access.session SET revoked_at = :at"
            + " WHERE token_hash = :tokenHash AND revoked_at IS NULL";
    private static final String REVOKE_OPEN_OF_USER = "UPDATE access.session SET revoked_at = :at"
            + " WHERE user_id = :userId AND revoked_at IS NULL AND expires_at > :at";

    private final DatabaseClient client;

    public SessionR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Session> create(Session session) {
        return client.sql(CREATE)
                .bind("userId", session.userId())
                .bind("tokenHash", session.tokenHash())
                .bind("createdAt", session.createdAt())
                .bind("expiresAt", session.expiresAt())
                .map(row -> row.get("id", UUID.class))
                .one()
                .map(id -> new Session(id, session.userId(), session.tokenHash(), session.createdAt(),
                        session.expiresAt(), session.revokedAt()));
    }

    @Override
    public Mono<Session> findByTokenHash(String tokenHash) {
        return client.sql(FIND_BY_HASH)
                .bind("tokenHash", tokenHash)
                .map(row -> new Session(row.get("id", UUID.class), row.get("user_id", UUID.class),
                        row.get("token_hash", String.class), row.get("created_at", Instant.class),
                        row.get("expires_at", Instant.class), row.get("revoked_at", Instant.class)))
                .one();
    }

    @Override
    public Mono<Void> revokeIfOpen(String tokenHash, Instant at) {
        return client.sql(REVOKE_IF_OPEN)
                .bind("at", at)
                .bind("tokenHash", tokenHash)
                .then();
    }

    @Override
    public Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at) {
        return client.sql(REVOKE_OPEN_OF_USER)
                .bind("at", at)
                .bind("userId", userId)
                .then();
    }
}
