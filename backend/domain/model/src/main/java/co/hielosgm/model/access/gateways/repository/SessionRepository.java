package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.Session;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: the sessions of the users, kept only by the hash of their token (ADR-009).
 */
public interface SessionRepository {

    /**
     * Saves a new session and returns it with the id that the database gave it.
     */
    Mono<Session> create(Session session);
}
