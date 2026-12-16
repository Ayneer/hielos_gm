package co.hielosgm.model.access.entity;

import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import java.time.Instant;
import java.util.UUID;

/**
 * FR-ACC-009: a person who uses the application, with a name and an email address.
 *
 * <p>Only the hash of the password is ever kept (NFR-SEC-001). A user is
 * {@link UserStatus#PENDING_PASSWORD} without a hash and {@link UserStatus#ACTIVE} with one; only an
 * active user can sign in.
 *
 * @param id the identifier that the database gave it; {@code null} while the user is not saved
 * @param organizationId the organization of the user
 * @param name the name of the person
 * @param email the address with which the user signs in
 * @param passwordHash the hash of the password; {@code null} while the user has none
 * @param status the state of the user
 * @param createdAt when the user was created
 */
public record User(UUID id, UUID organizationId, PersonNameValue name, EmailAddressValue email, String passwordHash,
        UserStatus status, Instant createdAt) {

    /**
     * Rejects an incomplete user, and a state that does not match the password.
     */
    public User {
        if (organizationId == null || name == null || email == null || status == null || createdAt == null) {
            throw new IllegalArgumentException("The organization, name, email, status and date of a user are required");
        }
        if (passwordHash != null && passwordHash.isBlank()) {
            throw new IllegalArgumentException("A password hash must have text when it is given");
        }
        if ((status == UserStatus.ACTIVE) != (passwordHash != null)) {
            throw new IllegalArgumentException("Only a user with a password hash is active");
        }
    }

    /**
     * Returns a new user, not saved yet, who still has to create a password.
     */
    public static User withoutPassword(UUID organizationId, PersonNameValue name, EmailAddressValue email,
            Instant createdAt) {
        return new User(null, organizationId, name, email, null, UserStatus.PENDING_PASSWORD, createdAt);
    }

    /**
     * FR-ACC-002: returns the user with the hash of a new password, active from now on.
     *
     * @param passwordHash the hash of the new password, never the password itself
     * @throws IllegalArgumentException if the hash is missing or blank
     */
    public User activateWithPasswordHash(String passwordHash) {
        if (passwordHash == null) {
            throw new IllegalArgumentException("The hash of the new password is required");
        }
        return new User(id, organizationId, name, email, passwordHash, UserStatus.ACTIVE, createdAt);
    }

    /**
     * Tells whether the user may sign in: only with a password, that is, when active.
     */
    public boolean canSignIn() {
        return status == UserStatus.ACTIVE;
    }
}
