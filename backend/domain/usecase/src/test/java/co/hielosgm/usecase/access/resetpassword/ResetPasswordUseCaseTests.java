package co.hielosgm.usecase.access.resetpassword;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.exception.PasswordTooWeakException;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.PasswordHasherService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.access.value.RawPasswordValue;
import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-002: a password link serves once and only within 30 minutes; with it the user creates or
 * resets the password, which is kept only as a hash, and becomes active. FR-ACC-003: it also closes the
 * open sessions of the user. Tested with doubles of the gateways, without database.
 */
class ResetPasswordUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "b".repeat(64);
    private static final String OTHER_HASH = "c".repeat(64);
    private static final String PASSWORD = "Hielo#2026";
    private static final String PASSWORD_HASH = "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA";
    private static final String OLD_PASSWORD_HASH = "$argon2id$v=19$m=19456,t=2,p=1$b2xk$dmllamE";

    private final List<String> steps = new ArrayList<>();
    private final Map<String, PasswordResetToken> links = new LinkedHashMap<>();
    private final Map<UUID, User> users = new LinkedHashMap<>();
    private final List<RawPasswordValue> hashed = new ArrayList<>();
    private final List<AuditEntry> events = new ArrayList<>();
    private final List<String> closedSessions = new ArrayList<>();
    private boolean usedByOther;

    private final PasswordTokenService tokensService = new PasswordTokenService() {
        @Override
        public Mono<PasswordLinkTokenValue> generateToken() {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<PasswordLinkTokenValue> hashReceivedToken(String token) {
            return TOKEN.equals(token) ? Mono.just(PasswordLinkTokenValue.of(TOKEN, HASH)) : Mono.empty();
        }
    };

    private final PasswordResetTokenRepository tokensRepository = new PasswordResetTokenRepository() {
        @Override
        public Mono<Void> save(PasswordResetToken token) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<PasswordResetToken> findByTokenHash(String tokenHash) {
            return Mono.justOrEmpty(links.get(tokenHash));
        }

        @Override
        public Mono<PasswordResetToken> markUsedIfUnused(PasswordResetToken used) {
            return Mono.fromCallable(() -> {
                steps.add("mark used");
                if (usedByOther) {
                    return null;
                }
                links.put(used.tokenHash(), used);
                return used;
            });
        }

        @Override
        public Mono<Void> revokeUnusedTokensOfUser(UUID userId, Instant at) {
            return Mono.fromRunnable(() -> {
                steps.add("revoke");
                links.replaceAll((hash, link) -> link.userId().equals(userId) && link.usedAt() == null
                        ? new PasswordResetToken(link.userId(), hash, at, null) : link);
            });
        }
    };

    private final UserRepository usersRepository = new UserRepository() {
        @Override
        public Mono<Boolean> existsAdministrator() {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<User> create(User user) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<User> findByEmail(EmailAddressValue email) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<User> findById(UUID id) {
            return Mono.justOrEmpty(users.get(id));
        }

        @Override
        public Mono<Void> updatePasswordHashAndStatus(User user) {
            return Mono.fromRunnable(() -> {
                steps.add("password");
                users.put(user.id(), user);
            });
        }
    };

    private final SessionRepository sessionsRepository = new SessionRepository() {
        @Override
        public Mono<Session> create(Session session) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<Session> findByTokenHash(String tokenHash) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<Void> revokeIfOpen(String tokenHash, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }

        @Override
        public Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at) {
            return Mono.fromRunnable(() -> {
                steps.add("close sessions");
                closedSessions.add(userId + "@" + at);
            });
        }
    };

    private final PasswordHasherService passwordHasherService = new PasswordHasherService() {
        @Override
        public Mono<String> hashPassword(RawPasswordValue password) {
            return Mono.fromSupplier(() -> {
                hashed.add(password);
                return PASSWORD_HASH;
            });
        }

        @Override
        public Mono<Boolean> passwordMatchesHash(RawPasswordValue password, String passwordHash) {
            return Mono.error(new UnsupportedOperationException("not used to reset a password"));
        }
    };

    private final ResetPasswordUseCase useCase = new ResetPasswordUseCase(tokensService, tokensRepository,
            usersRepository, sessionsRepository, passwordHasherService,
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> {
                steps.add("audit");
                events.add(entry);
            }), Clock.fixed(NOW, ZoneOffset.UTC)), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-002: a valid link creates the password, keeps only its hash and activates the user")
    void validLinkCreatesPassword() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD))).verifyComplete();

        assertThat(users.get(USER)).satisfies(user -> {
            assertThat(user.passwordHash()).isEqualTo(PASSWORD_HASH).isNotEqualTo(PASSWORD);
            assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
            assertThat(user.canSignIn()).isTrue();
        });
        assertThat(hashed).singleElement().satisfies(password -> assertThat(password.value()).isEqualTo(PASSWORD));
        assertThat(links.get(HASH).usedAt()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("FR-ACC-002: a used link does not serve and changes nothing")
    void usedLinkDoesNotServe() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));
        useCase.execute(command(TOKEN, PASSWORD)).block();
        steps.clear();

        StepVerifier.create(useCase.execute(command(TOKEN, "Otra#Clave9")))
                .verifyError(PasswordLinkInvalidException.class);

        assertThat(hashed).hasSize(1);
        assertThat(steps).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-002: an expired link does not serve and changes nothing")
    void expiredLinkDoesNotServe() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(PasswordResetToken.VALIDITY));

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD)))
                .verifyError(PasswordLinkExpiredException.class);

        assertThat(users.get(USER).status()).isEqualTo(UserStatus.PENDING_PASSWORD);
        assertThat(links.get(HASH).usedAt()).isNull();
        assertThat(steps).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-002: a link that does not exist, or a text that is not a token, does not serve")
    void unknownLinkDoesNotServe() {
        givenPendingUser();

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD)))
                .verifyError(PasswordLinkInvalidException.class);
        StepVerifier.create(useCase.execute(command("not a token", PASSWORD)))
                .verifyError(PasswordLinkInvalidException.class);
        StepVerifier.create(useCase.execute(command(null, PASSWORD)))
                .verifyError(PasswordLinkInvalidException.class);

        assertThat(steps).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-002: of two uses of the same link at the same time, only one sets the password")
    void concurrentUseDoesNotServe() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));
        usedByOther = true;

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD)))
                .verifyError(PasswordLinkInvalidException.class);

        assertThat(steps).containsExactly("mark used");
        assertThat(users.get(USER).status()).isEqualTo(UserStatus.PENDING_PASSWORD);
    }

    @Test
    @DisplayName("FR-ACC-002: a weak password changes nothing and the link still serves")
    void weakPasswordKeepsLink() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));

        StepVerifier.create(useCase.execute(command(TOKEN, "hielo2026")))
                .verifyError(PasswordTooWeakException.class);

        assertThat(steps).isEmpty();
        assertThat(links.get(HASH).usedAt()).isNull();
        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD))).verifyComplete();
    }

    @Test
    @DisplayName("FR-ACC-002: a used link revokes the other unused links of the user")
    void usedLinkRevokesOthers() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));
        givenLink(OTHER_HASH, NOW.minus(Duration.ofMinutes(5)));

        useCase.execute(command(TOKEN, PASSWORD)).block();

        assertThat(links.get(OTHER_HASH).expiresAt()).isEqualTo(NOW);
        assertThat(links.get(OTHER_HASH).usedAt()).isNull();
        assertThat(links.get(HASH).expiresAt())
                .isEqualTo(NOW.minus(Duration.ofMinutes(10)).plus(PasswordResetToken.VALIDITY));
        assertThat(steps).containsExactly("mark used", "password", "revoke", "close sessions", "audit");
    }

    @Test
    @DisplayName("FR-ACC-002: creating the first password is audited as a change of state by the user")
    void activationIsAudited() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));

        useCase.execute(command(TOKEN, PASSWORD)).block();

        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.entityType()).isEqualTo("user");
            assertThat(event.entityId()).isEqualTo(USER.toString());
            assertThat(event.action()).isEqualTo("access.reset-password");
            assertThat(event.previousValue()).isEqualTo(Map.of("status", "PENDING_PASSWORD"));
            assertThat(event.newValue()).isEqualTo(Map.of("status", "ACTIVE"));
            assertThat(event.createdBy()).isEqualTo(USER);
            assertThat(event.createdAt()).isEqualTo(NOW);
        });
    }

    @Test
    @DisplayName("FR-ACC-002: an active user resets the password, stays active and no field to audit changes")
    void activeUserResetsPassword() {
        users.put(USER, new User(USER, ORGANIZATION, new PersonNameValue("Ana"),
                new EmailAddressValue("ana@hielosgm.co"), OLD_PASSWORD_HASH, UserStatus.ACTIVE,
                NOW.minus(Duration.ofDays(3))));
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD))).verifyComplete();

        assertThat(users.get(USER).passwordHash()).isEqualTo(PASSWORD_HASH);
        assertThat(users.get(USER).status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(events).isEmpty();
        assertThat(steps).containsExactly("mark used", "password", "revoke", "close sessions");
    }

    @Test
    @DisplayName("FR-ACC-003: resetting the password closes every open session of the user at this moment")
    void resetClosesOpenSessions() {
        users.put(USER, new User(USER, ORGANIZATION, new PersonNameValue("Ana"),
                new EmailAddressValue("ana@hielosgm.co"), OLD_PASSWORD_HASH, UserStatus.ACTIVE,
                NOW.minus(Duration.ofDays(3))));
        givenLink(HASH, NOW.minus(Duration.ofMinutes(10)));

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD))).verifyComplete();

        assertThat(closedSessions).containsExactly(USER + "@" + NOW);
    }

    @Test
    @DisplayName("FR-ACC-003: a link that does not serve closes no session")
    void rejectedResetKeepsSessions() {
        givenPendingUser();
        givenLink(HASH, NOW.minus(PasswordResetToken.VALIDITY));

        StepVerifier.create(useCase.execute(command(TOKEN, PASSWORD)))
                .verifyError(PasswordLinkExpiredException.class);

        assertThat(closedSessions).isEmpty();
    }

    private void givenPendingUser() {
        users.put(USER, new User(USER, ORGANIZATION, new PersonNameValue("Ana"),
                new EmailAddressValue("ana@hielosgm.co"), null, UserStatus.PENDING_PASSWORD,
                NOW.minus(Duration.ofHours(1))));
    }

    private void givenLink(String hash, Instant issuedAt) {
        links.put(hash, new PasswordResetToken(USER, hash, issuedAt.plus(PasswordResetToken.VALIDITY), null));
    }

    private static ResetPasswordCommand command(String token, String password) {
        return new ResetPasswordCommand(token, password);
    }
}
