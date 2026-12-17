package co.hielosgm.usecase.access.signout;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import co.hielosgm.model.access.value.SessionTokenValue;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-003: closing the session revokes it, so its token no longer works; without a session there is
 * nothing to close and it still ends well (ADR-009). Tested with doubles of the gateways, without
 * database.
 */
class SignOutUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-17T15:00:00Z");
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String TOKEN_HASH = "d".repeat(64);

    private final List<String> revoked = new ArrayList<>();

    private final SessionTokenService tokensService = new SessionTokenService() {
        @Override
        public Mono<SessionTokenValue> generateToken() {
            return Mono.error(new UnsupportedOperationException("not used to sign out"));
        }

        @Override
        public Mono<SessionTokenValue> hashReceivedToken(String token) {
            return TOKEN.equals(token) ? Mono.just(SessionTokenValue.of(TOKEN, TOKEN_HASH)) : Mono.empty();
        }
    };

    private final SessionRepository sessionsRepository = new SessionRepository() {
        @Override
        public Mono<Session> create(Session session) {
            return Mono.error(new UnsupportedOperationException("not used to sign out"));
        }

        @Override
        public Mono<Session> findByTokenHash(String tokenHash) {
            return Mono.error(new UnsupportedOperationException("not used to sign out"));
        }

        @Override
        public Mono<Void> revokeIfOpen(String tokenHash, Instant at) {
            return Mono.fromRunnable(() -> revoked.add(tokenHash + "@" + at));
        }

        @Override
        public Mono<Void> revokeOpenSessionsOfUser(UUID userId, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to sign out"));
        }
    };

    private final SignOutUseCase useCase =
            new SignOutUseCase(tokensService, sessionsRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-003: signing out closes the session of the token at this moment")
    void signOutClosesSession() {
        StepVerifier.create(useCase.execute(new SignOutCommand(TOKEN))).verifyComplete();

        assertThat(revoked).containsExactly(TOKEN_HASH + "@" + NOW);
    }

    @Test
    @DisplayName("FR-ACC-003: signing out without a cookie, or with a text that is not a token, ends well")
    void signOutWithoutTokenDoesNothing() {
        for (String token : new String[] {null, "", "abc"}) {
            StepVerifier.create(useCase.execute(new SignOutCommand(token))).verifyComplete();
        }

        assertThat(revoked).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-003: the token of the command never shows in a log")
    void tokenIsMasked() {
        assertThat(new SignOutCommand(TOKEN).toString()).doesNotContain(TOKEN);
        assertThat(new SignOutCommand(TOKEN).token()).isEqualTo(TOKEN);
    }
}
