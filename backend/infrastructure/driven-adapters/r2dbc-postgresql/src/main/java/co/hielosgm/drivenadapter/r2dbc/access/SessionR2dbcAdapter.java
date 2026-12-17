package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: the sessions in {@code access.session} with R2DBC, kept only by the SHA-256 hash of their
 * token (ADR-009); PostgreSQL gives the id.
 */
@Component
public class SessionR2dbcAdapter implements SessionRepository {

    private static final String CREATE = "INSERT INTO access.session (user_id, token_hash, created_at, expires_at)"
            + " VALUES (:userId, :tokenHash, :createdAt, :expiresAt) RETURNING id";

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
}
