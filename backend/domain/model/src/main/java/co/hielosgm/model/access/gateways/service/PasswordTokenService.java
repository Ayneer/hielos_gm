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
    Mono<PasswordLinkTokenValue> generateToken();

    /**
     * FR-ACC-002: returns the token that arrived in a link, with its SHA-256 hash to look it up, or
     * nothing if the text cannot be a token of this application.
     */
    Mono<PasswordLinkTokenValue> hashReceivedToken(String token);
}
