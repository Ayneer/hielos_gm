package co.hielosgm.model.access.gateways.service;

import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: makes the secrets of the password links.
 */
public interface PasswordTokenService {

    /**
     * Returns a new random token that cannot be guessed, with its SHA-256 hash.
     */
    Mono<PasswordLinkTokenValue> generate();
}
