package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import java.time.Instant;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.Parameter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the password links in {@code access.password_reset_token} with R2DBC, kept only by the
 * SHA-256 hash of their token.
 */
@Component
public class PasswordResetTokenR2dbcAdapter implements PasswordResetTokenRepository {

    private static final String SAVE = "INSERT INTO access.password_reset_token"
            + " (user_id, token_hash, expires_at, used_at) VALUES (:userId, :tokenHash, :expiresAt, :usedAt)";

    private final DatabaseClient client;

    public PasswordResetTokenR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Void> save(PasswordResetToken token) {
        return client.sql(SAVE)
                .bind("userId", token.userId())
                .bind("tokenHash", token.tokenHash())
                .bind("expiresAt", token.expiresAt())
                .bind("usedAt", Parameter.fromOrEmpty(token.usedAt(), Instant.class))
                .then();
    }
}
