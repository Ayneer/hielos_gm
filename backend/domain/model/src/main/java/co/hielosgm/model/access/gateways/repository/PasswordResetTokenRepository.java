package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.PasswordResetToken;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the password links issued to the users, kept only by the hash of their token.
 */
public interface PasswordResetTokenRepository {

    /**
     * Saves a new link.
     */
    Mono<Void> save(PasswordResetToken token);
}
