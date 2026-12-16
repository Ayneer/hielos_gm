package co.hielosgm.model.access.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the initial administrator exists with name and email but cannot sign in until the
 * password is created.
 */
class UserTests {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final PersonNameValue ANA = new PersonNameValue("Ana Gómez");
    private static final EmailAddressValue EMAIL = new EmailAddressValue("admin@hielosgm.co");
    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    private static final String HASH = "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA";

    @Test
    @DisplayName("FR-ACC-009: a new user has name and email, no password, and waits to create it")
    void newUserWaitsForPassword() {
        User user = User.withoutPassword(ORGANIZATION, ANA, EMAIL, NOW);

        assertThat(user.id()).isNull();
        assertThat(user.organizationId()).isEqualTo(ORGANIZATION);
        assertThat(user.name()).isEqualTo(ANA);
        assertThat(user.email()).isEqualTo(EMAIL);
        assertThat(user.passwordHash()).isNull();
        assertThat(user.status()).isEqualTo(UserStatus.PENDING_PASSWORD);
        assertThat(user.createdAt()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("FR-ACC-009: access is blocked while the user has no password")
    void accessIsBlockedWithoutPassword() {
        assertThat(User.withoutPassword(ORGANIZATION, ANA, EMAIL, NOW).canSignIn()).isFalse();
    }

    @Test
    @DisplayName("FR-ACC-009: a user with a password hash is active and can sign in")
    void userWithPasswordCanSignIn() {
        User user = new User(ID, ORGANIZATION, ANA, EMAIL, HASH, UserStatus.ACTIVE, NOW);

        assertThat(user.canSignIn()).isTrue();
    }

    @Test
    @DisplayName("FR-ACC-009: the state must match the password: active only with a hash")
    void stateMatchesPassword() {
        assertThatThrownBy(() -> new User(ID, ORGANIZATION, ANA, EMAIL, null, UserStatus.ACTIVE, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(ID, ORGANIZATION, ANA, EMAIL, HASH, UserStatus.PENDING_PASSWORD, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(ID, ORGANIZATION, ANA, EMAIL, " ", UserStatus.ACTIVE, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: the name is required")
    void nameIsRequired() {
        assertThatThrownBy(() -> User.withoutPassword(ORGANIZATION, null, EMAIL, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: the organization, email, state and date are required")
    void requiredFields() {
        assertThatThrownBy(() -> User.withoutPassword(null, ANA, EMAIL, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> User.withoutPassword(ORGANIZATION, ANA, null, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> User.withoutPassword(ORGANIZATION, ANA, EMAIL, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(ID, ORGANIZATION, ANA, EMAIL, null, null, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-002: creating the password keeps its hash and makes the user active")
    void withPasswordActivates() {
        User pending = new User(ID, ORGANIZATION, ANA, EMAIL, null, UserStatus.PENDING_PASSWORD, NOW);

        User active = pending.activateWithPasswordHash(HASH);

        assertThat(active.passwordHash()).isEqualTo(HASH);
        assertThat(active.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(active.canSignIn()).isTrue();
        assertThat(active).usingRecursiveComparison().ignoringFields("passwordHash", "status").isEqualTo(pending);
    }

    @Test
    @DisplayName("FR-ACC-002: a new password replaces the hash of an active user, who stays active")
    void withPasswordReplacesHash() {
        User active = new User(ID, ORGANIZATION, ANA, EMAIL, HASH, UserStatus.ACTIVE, NOW);

        User changed = active.activateWithPasswordHash("$argon2id$v=19$m=19456,t=2,p=1$b3RyYQ$bnVldm8");

        assertThat(changed.passwordHash()).isNotEqualTo(HASH);
        assertThat(changed.status()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    @DisplayName("FR-ACC-002: a password hash is required to set the password")
    void withPasswordNeedsHash() {
        User pending = User.withoutPassword(ORGANIZATION, ANA, EMAIL, NOW);

        assertThatThrownBy(() -> pending.activateWithPasswordHash(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pending.activateWithPasswordHash(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
