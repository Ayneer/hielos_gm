package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import io.r2dbc.spi.Parameters;
import io.r2dbc.spi.R2dbcType;
import java.time.Instant;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the password links in {@code access.password_reset_token} with R2DBC, kept only by the
 * SHA-256 hash of their token. FR-ACC-002: finds a link by that hash, marks it used once and revokes
 * the unused ones.
 */
@Component
public class PasswordResetTokenR2dbcAdapter implements PasswordResetTokenRepository {

    private static final String SAVE = "INSERT INTO access.password_reset_token"
            + " (user_id, token_hash, expires_at, used_at) VALUES (:userId, :tokenHash, :expiresAt, :usedAt)";
    private static final String FIND_BY_HASH = "SELECT user_id, token_hash, expires_at, used_at"
            + " FROM access.password_reset_token WHERE token_hash = :tokenHash";
    // Only an unused link is marked: of two uses at the same time, the second waits for the first and
    // then finds the link used, so it updates nothing.
    private static final String MARK_USED = "UPDATE access.password_reset_token SET used_at = :usedAt"
            + " WHERE token_hash = :tokenHash AND used_at IS NULL";
    private static final String REVOKE_UNUSED = "UPDATE access.password_reset_token SET expires_at = :at"
            + " WHERE user_id = :userId AND used_at IS NULL AND expires_at > :at";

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
                .bind("usedAt", Parameters.in(R2dbcType.TIMESTAMP_WITH_TIME_ZONE, token.usedAt()))
                .then();
    }

    @Override
    public Mono<PasswordResetToken> findByTokenHash(String tokenHash) {
        return client.sql(FIND_BY_HASH)
                .bind("tokenHash", tokenHash)
                .map(row -> new PasswordResetToken(row.get("user_id", UUID.class), row.get("token_hash", String.class),
                        row.get("expires_at", Instant.class), row.get("used_at", Instant.class)))
                .one();
    }

    @Override
    public Mono<PasswordResetToken> markUsedIfUnused(PasswordResetToken used) {
        return client.sql(MARK_USED)
                .bind("usedAt", used.usedAt())
                .bind("tokenHash", used.tokenHash())
                .fetch()
                .rowsUpdated()
                .filter(rows -> rows == 1)
                .map(rows -> used);
    }

    @Override
    public Mono<Void> revokeUnusedTokensOfUser(UUID userId, Instant at) {
        return client.sql(REVOKE_UNUSED)
                .bind("at", at)
                .bind("userId", userId)
                .then();
    }
}
