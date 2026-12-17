package co.hielosgm.model.access.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.value.SessionTokenValue;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-001: a session opened by signing in keeps only the hash of its token and lasts 24 hours
 * (ADR-009). FR-ACC-003: it works only while it is open and before it expires.
 */
class SessionTests {

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final Instant NOW = Instant.parse("2026-12-17T15:00:00Z");
    private static final String VALUE = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "a".repeat(64);

    @Test
    @DisplayName("FR-ACC-001: a new session keeps the hash of the token, not the token, and expires in 24 hours")
    void opensForTwentyFourHours() {
        Session session = Session.openFor(USER, SessionTokenValue.of(VALUE, HASH), NOW);

        assertThat(session.id()).isNull();
        assertThat(session.userId()).isEqualTo(USER);
        assertThat(session.tokenHash()).isEqualTo(HASH);
        assertThat(session.createdAt()).isEqualTo(NOW);
        assertThat(session.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
        assertThat(session.revokedAt()).isNull();
        assertThat(Session.VALIDITY).isEqualTo(Duration.ofHours(24));
        assertThat(session.toString()).doesNotContain(VALUE);
    }

    @Test
    @DisplayName("FR-ACC-001: a session needs its user, token and moment of sign-in")
    void openRequiresEverything() {
        SessionTokenValue token = SessionTokenValue.of(VALUE, HASH);

        assertThatThrownBy(() -> Session.openFor(null, token, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Session.openFor(USER, null, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Session.openFor(USER, token, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-001: a session needs its creation and expiry, and expires after it is created")
    void rejectsInvalidDates() {
        Instant later = NOW.plusSeconds(1);

        assertThatThrownBy(() -> new Session(null, USER, HASH, null, later, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Session(null, USER, HASH, NOW, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Session(null, USER, HASH, NOW, NOW, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Session(null, null, HASH, NOW, later, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new Session(UUID.randomUUID(), USER, HASH, NOW, later, later).revokedAt()).isEqualTo(later);
    }

    @ParameterizedTest(name = "FR-ACC-001: \"{0}\" is not the SHA-256 hash of a session token")
    @NullAndEmptySource
    @ValueSource(strings = {"abc", VALUE})
    @DisplayName("FR-ACC-001: a session keeps only a SHA-256 hash")
    void rejectsWhatIsNotAHash(String tokenHash) {
        assertThatThrownBy(() -> new Session(null, USER, tokenHash, NOW, NOW.plusSeconds(1), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-003: an open session works from its sign-in until just before it expires")
    void openSessionIsActiveUntilExpiry() {
        Session session = Session.openFor(USER, SessionTokenValue.of(VALUE, HASH), NOW);

        assertThat(session.isActiveAt(NOW)).isTrue();
        assertThat(session.isActiveAt(NOW.plus(Duration.ofHours(24)).minusNanos(1))).isTrue();
    }

    @Test
    @DisplayName("FR-ACC-003: an expired session no longer works, from the moment it expires")
    void expiredSessionIsNotActive() {
        Session session = Session.openFor(USER, SessionTokenValue.of(VALUE, HASH), NOW);

        assertThat(session.isActiveAt(NOW.plus(Duration.ofHours(24)))).isFalse();
        assertThat(session.isActiveAt(NOW.plus(Duration.ofDays(2)))).isFalse();
    }

    @Test
    @DisplayName("FR-ACC-003: a closed session no longer works, even before it expires")
    void closedSessionIsNotActive() {
        Session closed = new Session(UUID.randomUUID(), USER, HASH, NOW, NOW.plus(Session.VALIDITY),
                NOW.plusSeconds(60));

        assertThat(closed.isActiveAt(NOW.plusSeconds(120))).isFalse();
        assertThat(closed.isActiveAt(NOW.plusSeconds(30))).isFalse();
    }

    @Test
    @DisplayName("FR-ACC-003: whether a session works needs the moment to check it")
    void activeCheckNeedsMoment() {
        Session session = Session.openFor(USER, SessionTokenValue.of(VALUE, HASH), NOW);

        assertThatThrownBy(() -> session.isActiveAt(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
