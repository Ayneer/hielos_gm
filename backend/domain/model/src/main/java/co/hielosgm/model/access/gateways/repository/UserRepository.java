package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.User;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the users of the organization.
 */
public interface UserRepository {

    /**
     * Tells whether some user already has the administrator role.
     */
    Mono<Boolean> existsAdministrator();

    /**
     * Saves a new user and returns it with the id that the database gave it.
     */
    Mono<User> create(User user);
}
