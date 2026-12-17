package co.hielosgm.model.access.gateways.service;

import co.hielosgm.model.access.value.SessionTokenValue;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: makes the secrets of the sessions (ADR-009).
 */
public interface SessionTokenService {

    /**
     * Returns a new random token that cannot be guessed, with its SHA-256 hash.
     */
    Mono<SessionTokenValue> generateToken();
}
