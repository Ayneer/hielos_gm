package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.PasswordResetToken;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the password links issued to the users, kept only by the hash of their token.
 */
public interface PasswordResetTokenRepository {

    /**
     * Saves a new link.
     */
    Mono<Void> save(PasswordResetToken token);

    /**
     * FR-ACC-002: returns the link whose token has the given SHA-256 hash, or nothing if there is none.
     */
    Mono<PasswordResetToken> findByTokenHash(String tokenHash);

    /**
     * FR-ACC-002: saves the moment of use of a link, only if nobody used it before. Of two uses at the
     * same time only one is saved.
     *
     * @param used the link with its moment of use
     * @return the used link, or nothing if the link was already used
     */
    Mono<PasswordResetToken> markUsedIfUnused(PasswordResetToken used);

    /**
     * FR-ACC-002: makes every unused link of the user expire at the given moment, so only the next link
     * serves.
     */
    Mono<Void> revokeUnusedTokensOfUser(UUID userId, Instant at);
}
