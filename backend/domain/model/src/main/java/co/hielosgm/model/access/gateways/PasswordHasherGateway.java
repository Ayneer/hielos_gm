package co.hielosgm.model.access.gateways;

import co.hielosgm.model.access.RawPassword;
import reactor.core.publisher.Mono;

/**
 * NFR-SEC-001: turns a password into a hash that can be stored, and checks a password against it.
 */
public interface PasswordHasherGateway {

    /**
     * Returns a new hash of the password, with its own random salt and parameters (ADR-003).
     */
    Mono<String> hash(RawPassword password);

    /**
     * Tells whether the password is the one that produced the hash; a missing or invalid hash never
     * matches.
     */
    Mono<Boolean> matches(RawPassword password, String passwordHash);
}
