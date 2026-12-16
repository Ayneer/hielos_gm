package co.hielosgm.model.access.gateways.service;

import co.hielosgm.model.access.value.RawPasswordValue;
import reactor.core.publisher.Mono;

/**
 * NFR-SEC-001: turns a password into a hash that can be stored, and checks a password against it.
 */
public interface PasswordHasherService {

    /**
     * Returns a new hash of the password, with its own random salt and parameters (ADR-003).
     */
    Mono<String> hashPassword(RawPasswordValue password);

    /**
     * Tells whether the password is the one that produced the hash; a missing or invalid hash never
     * matches.
     */
    Mono<Boolean> passwordMatchesHash(RawPasswordValue password, String passwordHash);
}
