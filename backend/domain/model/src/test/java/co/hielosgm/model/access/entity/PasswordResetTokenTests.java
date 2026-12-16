package co.hielosgm.model.access.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.exception.PasswordLinkExpiredException;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-ACC-009: the link to create the password keeps only the hash of its token and expires in 30
 * minutes.
 */
class PasswordResetTokenTests {

    private static final String VALUE = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "a".repeat(64);

    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    private static final PasswordLinkTokenValue TOKEN =
            PasswordLinkTokenValue.of(VALUE, HASH);

    @Test
    @DisplayName("FR-ACC-009: an issued link keeps the hash, expires in 30 minutes and is unused")
    void issuedLink() {
        PasswordResetToken link = PasswordResetToken.issue(USER, TOKEN, NOW);

        assertThat(link.userId()).isEqualTo(USER);
        assertThat(link.tokenHash()).isEqualTo(HASH);
        assertThat(link.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(link.usedAt()).isNull();
        assertThat(link.toString()).doesNotContain(VALUE);
    }

    @Test
    @DisplayName("FR-ACC-009: a link never keeps the token itself, only its SHA-256 hash")
    void keepsOnlyTheHash() {
        Instant expiry = NOW.plus(PasswordResetToken.VALIDITY);

        assertThatThrownBy(() -> new PasswordResetToken(USER, VALUE, expiry, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: a link needs a user, a token and dates")
    void requiredFields() {
        Instant expiry = NOW.plus(PasswordResetToken.VALIDITY);

        assertThatThrownBy(() -> new PasswordResetToken(null, HASH, expiry, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PasswordResetToken(USER, HASH, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordResetToken.issue(USER, null, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordResetToken.issue(USER, TOKEN, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-002: a valid link is used once: it keeps the moment of its use")
    void validLinkIsUsed() {
        PasswordResetToken link = PasswordResetToken.issue(USER, TOKEN, NOW);
        Instant use = NOW.plus(Duration.ofMinutes(29));

        PasswordResetToken used = link.markUsedIfStillValid(use);

        assertThat(used.usedAt()).isEqualTo(use);
        assertThat(used).usingRecursiveComparison().ignoringFields("usedAt").isEqualTo(link);
    }

    @Test
    @DisplayName("FR-ACC-002: a used link does not serve again")
    void usedLinkDoesNotServe() {
        PasswordResetToken used = PasswordResetToken.issue(USER, TOKEN, NOW).markUsedIfStillValid(NOW.plusSeconds(60));
        Instant again = NOW.plusSeconds(120);

        assertThatThrownBy(() -> used.markUsedIfStillValid(again)).isInstanceOf(PasswordLinkInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-002: an expired link does not serve, from the minute 30 on")
    void expiredLinkDoesNotServe() {
        PasswordResetToken link = PasswordResetToken.issue(USER, TOKEN, NOW);
        Instant expiry = NOW.plus(PasswordResetToken.VALIDITY);

        assertThatThrownBy(() -> link.markUsedIfStillValid(expiry)).isInstanceOf(PasswordLinkExpiredException.class);
        assertThatThrownBy(() -> link.markUsedIfStillValid(expiry.plusSeconds(1)))
                .isInstanceOf(PasswordLinkExpiredException.class);
        assertThat(link.markUsedIfStillValid(expiry.minusMillis(1)).usedAt()).isEqualTo(expiry.minusMillis(1));
    }

    @Test
    @DisplayName("FR-ACC-002: a used link that is also expired answers as used")
    void usedAndExpiredLinkAnswersUsed() {
        PasswordResetToken used = PasswordResetToken.issue(USER, TOKEN, NOW).markUsedIfStillValid(NOW.plusSeconds(60));
        Instant late = NOW.plus(Duration.ofHours(1));

        assertThatThrownBy(() -> used.markUsedIfStillValid(late)).isInstanceOf(PasswordLinkInvalidException.class);
    }

    @Test
    @DisplayName("FR-ACC-002: the moment of use is required")
    void useNeedsMoment() {
        PasswordResetToken link = PasswordResetToken.issue(USER, TOKEN, NOW);

        assertThatThrownBy(() -> link.markUsedIfStillValid(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
