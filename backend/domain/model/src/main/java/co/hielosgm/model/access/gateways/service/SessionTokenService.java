package co.hielosgm.model.access.gateways.service;

import co.hielosgm.model.access.value.SessionTokenValue;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: makes the secrets of the sessions (ADR-009). FR-ACC-003: hashes the one that comes back in
 * the cookie.
 */
public interface SessionTokenService {

    /**
     * Returns a new random token that cannot be guessed, with its SHA-256 hash.
     */
    Mono<SessionTokenValue> generateToken();

    /**
     * FR-ACC-003: returns the token that arrived in the cookie, with its SHA-256 hash to look it up, or
     * nothing if the text cannot be a session token of this application.
     */
    Mono<SessionTokenValue> hashReceivedToken(String token);
}
