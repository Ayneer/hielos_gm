package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-001: the secret of a session goes only to the browser, and never shows when it is printed
 * (ADR-009).
 */
class SessionTokenValueTests {

    private static final String VALUE = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "a".repeat(64);

    @Test
    @DisplayName("FR-ACC-001: the token keeps its value for the cookie and its hash for the database")
    void keepsValueAndHash() {
        SessionTokenValue token = SessionTokenValue.of(VALUE, HASH);

        assertThat(token.value()).isEqualTo(VALUE);
        assertThat(token.hash()).isEqualTo(HASH);
    }

    @Test
    @DisplayName("FR-ACC-001: the text of a session token is masked and never contains its value or hash")
    void textIsMasked() {
        SessionTokenValue token = SessionTokenValue.of(VALUE, HASH);

        assertThat(token).hasToString("***");
        assertThat(String.valueOf(token)).doesNotContain(VALUE).doesNotContain(HASH);
    }

    @ParameterizedTest(name = "FR-ACC-001: \"{0}\" is not a session token")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("FR-ACC-001: a session token needs a value")
    void rejectsMissingValue(String value) {
        assertThatThrownBy(() -> SessionTokenValue.of(value, HASH)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "FR-ACC-001: \"{0}\" is not a SHA-256 hash")
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    @DisplayName("FR-ACC-001: a session token needs the SHA-256 hash of its value")
    void rejectsInvalidHash(String hash) {
        assertThatThrownBy(() -> SessionTokenValue.of(VALUE, hash)).isInstanceOf(IllegalArgumentException.class);
    }
}
