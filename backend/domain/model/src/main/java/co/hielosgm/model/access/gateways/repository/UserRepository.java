package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.value.EmailAddressValue;
import java.util.UUID;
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

    /**
     * FR-ACC-002: returns the user with the given email address, or nothing if there is none.
     */
    Mono<User> findByEmail(EmailAddressValue email);

    /**
     * FR-ACC-002: returns the user with the given id, or nothing if there is none.
     */
    Mono<User> findById(UUID id);

    /**
     * FR-ACC-002: saves the password hash and the state of an existing user.
     */
    Mono<Void> updatePasswordHashAndStatus(User user);
}
