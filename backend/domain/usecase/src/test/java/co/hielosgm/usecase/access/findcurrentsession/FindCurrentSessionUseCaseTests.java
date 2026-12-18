package co.hielosgm.usecase.access.findcurrentsession;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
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
 * FR-ACC-003: the token of the cookie gives the session only while it is open and not expired, and only
 * for a user who can still sign in; otherwise the request has no session (ADR-009). Tested with doubles
 * of the gateways, without database.
 */
class FindCurrentSessionUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-17T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID SESSION = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String TOKEN_HASH = "d".repeat(64);
    private static final String PASSWORD_HASH = "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA";
    private static final RoleAssignmentValue ADMINISTRATOR =
            new RoleAssignmentValue("ADMINISTRATOR", RoleScope.ORGANIZATION, null);

    private final Map<String, Session> sessions = new LinkedHashMap<>();
    private final Map<UUID, User> users = new LinkedHashMap<>();
    private final List<String> lookedUp = new ArrayList<>();

    private final SessionTokenService tokensService = new SessionTokenService() {
        @Override
        public Mono<SessionTokenValue> generateToken() {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<SessionTokenValue> hashReceivedToken(String token) {
            return TOKEN.equals(token) ? Mono.just(SessionTokenValue.of(TOKEN, TOKEN_HASH)) : Mono.empty();
        }
    };

    private final SessionRepository sessionsRepository = new SessionRepository() {
        @Override
        public Mono<Session> create(Session session) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<Session> findByTokenHash(String tokenHash) {
            lookedUp.add(tokenHash);
            return Mono.justOrEmpty(sessions.get(tokenHash));
        }

        @Override
        public Mono<Void> revokeIfOpen(String tokenHash, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }
    };

    private final UserRepository usersRepository = new UserRepository() {
        @Override
        public Mono<Boolean> existsAdministrator() {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<User> create(User user) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<User> findByEmail(EmailAddressValue email) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<User> findById(UUID id) {
            return Mono.justOrEmpty(users.get(id));
        }

        @Override
        public Mono<Void> updatePasswordHashAndStatus(User user) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }
    };

    private final RoleRepository rolesRepository = new RoleRepository() {
        @Override
        public Mono<Role> create(Role role) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Mono<Void> assignToOrganization(UUID userId, UUID roleId) {
            return Mono.error(new UnsupportedOperationException("not used to find the session"));
        }

        @Override
        public Flux<RoleAssignmentValue> findActiveAssignmentsOfUser(UUID userId) {
            return Flux.just(ADMINISTRATOR);
        }
    };

    private final FindCurrentSessionUseCase useCase = new FindCurrentSessionUseCase(tokensService,
            sessionsRepository, usersRepository, rolesRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-003: an open session that has not expired gives its user, roles and expiry")
    void activeSessionIsFound() {
        givenUser(UserStatus.ACTIVE);
        givenSession(NOW.minus(Duration.ofHours(23)), null);

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .assertNext(result -> {
                    assertThat(result.user().id()).isEqualTo(USER);
                    assertThat(result.roles()).containsExactly(ADMINISTRATOR);
                    assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
                })
                .verifyComplete();
        assertThat(lookedUp).containsExactly(TOKEN_HASH);
    }

    @Test
    @DisplayName("FR-ACC-003: a session that reached its 24 hours no longer works")
    void expiredSessionIsRejected() {
        givenUser(UserStatus.ACTIVE);
        givenSession(NOW.minus(Session.VALIDITY), null);

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .verifyError(SessionInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-003: a closed session no longer works, even before it expires")
    void closedSessionIsRejected() {
        givenUser(UserStatus.ACTIVE);
        givenSession(NOW.minus(Duration.ofHours(1)), NOW.minus(Duration.ofMinutes(5)));

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .verifyError(SessionInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-003: a token without session is rejected")
    void unknownTokenIsRejected() {
        givenUser(UserStatus.ACTIVE);

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .verifyError(SessionInvalidException.class);
        assertThat(lookedUp).containsExactly(TOKEN_HASH);
    }

    @Test
    @DisplayName("FR-ACC-003: without a cookie, or with a text that is not a token, nothing is looked up")
    void missingOrMalformedTokenIsRejected() {
        for (String token : new String[] {null, "", "abc"}) {
            StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(token)))
                    .verifyError(SessionInvalidException.class);
        }

        assertThat(lookedUp).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-003: the session of a user who can no longer sign in does not work")
    void userWhoCannotSignInIsRejected() {
        givenUser(UserStatus.PENDING_PASSWORD);
        givenSession(NOW.minus(Duration.ofHours(1)), null);

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .verifyError(SessionInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-003: the session of a user that does not exist does not work")
    void sessionWithoutUserIsRejected() {
        givenSession(NOW.minus(Duration.ofHours(1)), null);

        StepVerifier.create(useCase.execute(new FindCurrentSessionQuery(TOKEN)))
                .verifyError(SessionInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-003: the token of the query never shows in a log")
    void tokenIsMasked() {
        assertThat(new FindCurrentSessionQuery(TOKEN).toString()).doesNotContain(TOKEN);
        assertThat(new FindCurrentSessionQuery(TOKEN).token()).isEqualTo(TOKEN);
    }

    private void givenUser(UserStatus status) {
        users.put(USER, new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"),
                new EmailAddressValue("ana@hielosgm.co"), status == UserStatus.ACTIVE ? PASSWORD_HASH : null,
                status, NOW.minus(Duration.ofDays(3))));
    }

    private void givenSession(Instant createdAt, Instant revokedAt) {
        sessions.put(TOKEN_HASH, new Session(SESSION, USER, TOKEN_HASH, createdAt, createdAt.plus(Session.VALIDITY),
                revokedAt));
    }
}
