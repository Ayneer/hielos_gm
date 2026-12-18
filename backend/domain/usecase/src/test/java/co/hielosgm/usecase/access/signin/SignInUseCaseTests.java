package co.hielosgm.usecase.access.signin;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.exception.InvalidCredentialsException;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.PasswordHasherService;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.access.value.RawPasswordValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.model.access.value.SessionTokenValue;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-001: an active user with a valid email and password signs in and gets a session of 24 hours
 * with the user's roles; anyone else is rejected the same way, without a session (ADR-009). Tested
 * with doubles of the gateways, without database.
 */
class SignInUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-17T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SESSION = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final EmailAddressValue EMAIL = new EmailAddressValue("ana@hielosgm.co");
    private static final String PASSWORD = "Hielo#2026";
    private static final String PASSWORD_HASH = "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA";
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String TOKEN_HASH = "d".repeat(64);
    private static final RoleAssignmentValue ADMINISTRATOR =
            new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null);

    private final Map<String, User> users = new LinkedHashMap<>();
    private final List<String> checkedHashes = new ArrayList<>();
    private final List<Session> sessions = new ArrayList<>();
    private final List<UUID> rolesAskedFor = new ArrayList<>();

    private final UserRepository usersRepository = new UserRepository() {
        @Override
        public Mono<Boolean> existsAdministrator() {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<User> create(User user) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<User> findByEmail(EmailAddressValue email) {
            return Mono.justOrEmpty(users.get(email.value()));
        }

        @Override
        public Mono<User> findById(UUID id) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<Void> updatePasswordHashAndStatus(User user) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }
    };

    private final RoleRepository rolesRepository = new RoleRepository() {
        @Override
        public Mono<Role> create(Role role) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<Void> assignToOrganization(UUID userId, UUID roleId) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Flux<RoleAssignmentValue> findActiveAssignmentsOfUser(UUID userId) {
            rolesAskedFor.add(userId);
            return Flux.just(ADMINISTRATOR);
        }
    };

    private final SessionRepository sessionsRepository = new SessionRepository() {
        @Override
        public Mono<Session> create(Session session) {
            sessions.add(session);
            return Mono.just(new Session(SESSION, session.userId(), session.tokenHash(), session.createdAt(),
                    session.expiresAt(), session.revokedAt()));
        }

        @Override
        public Mono<Session> findByTokenHash(String tokenHash) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<Void> revokeIfOpen(String tokenHash, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }
    };

    private final PasswordHasherService passwordHasherService = new PasswordHasherService() {
        @Override
        public Mono<String> hashPassword(RawPasswordValue password) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }

        @Override
        public Mono<Boolean> passwordMatchesHash(RawPasswordValue password, String passwordHash) {
            checkedHashes.add(passwordHash);
            return Mono.just(PASSWORD.equals(password.value()) && PASSWORD_HASH.equals(passwordHash));
        }
    };

    private final SessionTokenService tokensService = new SessionTokenService() {
        @Override
        public Mono<SessionTokenValue> generateToken() {
            return Mono.just(SessionTokenValue.of(TOKEN, TOKEN_HASH));
        }

        @Override
        public Mono<SessionTokenValue> hashReceivedToken(String token) {
            return Mono.error(new UnsupportedOperationException("not used to sign in"));
        }
    };

    private final SignInUseCase useCase = new SignInUseCase(usersRepository, rolesRepository, sessionsRepository,
            passwordHasherService, tokensService, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-001: an active user with a valid email and password gets a session of 24 hours and the roles")
    void validCredentialsOpenSession() {
        User user = activeUser();

        StepVerifier.create(useCase.execute(command(PASSWORD)))
                .assertNext(result -> {
                    assertThat(result.user()).isEqualTo(user);
                    assertThat(result.roles()).containsExactly(ADMINISTRATOR);
                    assertThat(result.token().value()).isEqualTo(TOKEN);
                    assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
                })
                .verifyComplete();

        assertThat(sessions).singleElement().satisfies(session -> {
            assertThat(session.userId()).isEqualTo(USER);
            assertThat(session.tokenHash()).isEqualTo(TOKEN_HASH);
            assertThat(session.createdAt()).isEqualTo(NOW);
            assertThat(session.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
        });
        assertThat(checkedHashes).containsExactly(PASSWORD_HASH);
        assertThat(rolesAskedFor).containsExactly(USER);
    }

    @Test
    @DisplayName("FR-ACC-001: a wrong password is rejected with INVALID_CREDENTIALS and opens no session")
    void wrongPasswordIsRejected() {
        activeUser();

        StepVerifier.create(useCase.execute(command("Hielo#2027")))
                .verifyError(InvalidCredentialsException.class);

        assertThat(sessions).isEmpty();
        assertThat(rolesAskedFor).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-001: an email without account is rejected the same way, after checking a fixed hash")
    void unknownEmailIsRejectedTheSameWay() {
        StepVerifier.create(useCase.execute(command(PASSWORD)))
                .verifyError(InvalidCredentialsException.class);

        assertThat(checkedHashes).containsExactly(SignInUseCase.UNKNOWN_USER_PASSWORD_HASH);
        assertThat(sessions).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-001: a user who cannot sign in (without password) is rejected the same way, without session")
    void inactiveUserIsRejected() {
        users.put(EMAIL.value(), new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"), EMAIL, null,
                UserStatus.PENDING_PASSWORD, NOW));

        StepVerifier.create(useCase.execute(command(PASSWORD)))
                .verifyError(InvalidCredentialsException.class);

        assertThat(checkedHashes).containsExactly(SignInUseCase.UNKNOWN_USER_PASSWORD_HASH);
        assertThat(sessions).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-001: even matching the fixed hash, no account or a user who cannot sign in is rejected")
    void matchingFixedHashWithoutUserIsRejected() {
        SignInUseCase alwaysMatching = new SignInUseCase(usersRepository, rolesRepository, sessionsRepository,
                new PasswordHasherService() {
                    @Override
                    public Mono<String> hashPassword(RawPasswordValue password) {
                        return Mono.error(new UnsupportedOperationException("not used to sign in"));
                    }

                    @Override
                    public Mono<Boolean> passwordMatchesHash(RawPasswordValue password, String passwordHash) {
                        checkedHashes.add(passwordHash);
                        return Mono.just(true);
                    }
                }, tokensService, Clock.fixed(NOW, ZoneOffset.UTC));

        StepVerifier.create(alwaysMatching.execute(command(PASSWORD)))
                .verifyError(InvalidCredentialsException.class);

        users.put(EMAIL.value(), new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"), EMAIL, null,
                UserStatus.PENDING_PASSWORD, NOW));
        StepVerifier.create(alwaysMatching.execute(command(PASSWORD)))
                .verifyError(InvalidCredentialsException.class);

        assertThat(checkedHashes).containsOnly(SignInUseCase.UNKNOWN_USER_PASSWORD_HASH).hasSize(2);
        assertThat(sessions).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-001: a password longer than 128 characters is rejected without looking it up or hashing it")
    void tooLongPasswordIsRejectedWithoutHashing() {
        activeUser();

        StepVerifier.create(useCase.execute(command("A#1" + "a".repeat(126))))
                .verifyError(InvalidCredentialsException.class);

        assertThat(checkedHashes).isEmpty();
        assertThat(sessions).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-001: a password of exactly 128 characters is still checked against the hash")
    void longestPasswordIsChecked() {
        activeUser();

        StepVerifier.create(useCase.execute(command("A#1" + "a".repeat(125))))
                .verifyError(InvalidCredentialsException.class);

        assertThat(checkedHashes).containsExactly(PASSWORD_HASH);
    }

    @Test
    @DisplayName("FR-ACC-001: the fixed hash for users without password is a real Argon2id hash of the same parameters")
    void fixedHashIsArgon2id() {
        assertThat(SignInUseCase.UNKNOWN_USER_PASSWORD_HASH).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
    }

    @Test
    @DisplayName("FR-ACC-001: the command and the result never show the password or the token")
    void textsAreMasked() {
        User user = activeUser();
        SignInCommand command = command(PASSWORD);
        SignInResult result = new SignInResult(user, List.of(ADMINISTRATOR), SessionTokenValue.of(TOKEN, TOKEN_HASH),
                NOW);

        assertThat(command.toString()).doesNotContain(PASSWORD).contains("ana@hielosgm.co");
        assertThat(result.toString()).doesNotContain(TOKEN).doesNotContain(TOKEN_HASH);
    }

    private User activeUser() {
        User user = new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"), EMAIL, PASSWORD_HASH,
                UserStatus.ACTIVE, NOW);
        users.put(EMAIL.value(), user);
        return user;
    }

    private static SignInCommand command(String password) {
        return new SignInCommand(EMAIL, RawPasswordValue.of(password));
    }
}
