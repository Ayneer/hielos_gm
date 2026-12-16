package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009: the secret of a password link never shows its value when it is printed.
 */
class PasswordLinkTokenValueTests {

    static final String VALUE = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    static final String HASH = "a".repeat(64);

    @Test
    @DisplayName("FR-ACC-009: the token keeps its value for the link and its hash for the database")
    void keepsValueAndHash() {
        PasswordLinkTokenValue token = PasswordLinkTokenValue.of(VALUE, HASH);

        assertThat(token.value()).isEqualTo(VALUE);
        assertThat(token.hash()).isEqualTo(HASH);
    }

    @Test
    @DisplayName("FR-ACC-009: the text of a token is masked and never contains its value")
    void textIsMasked() {
        PasswordLinkTokenValue token = PasswordLinkTokenValue.of(VALUE, HASH);

        assertThat(token).hasToString("***");
        assertThat(String.valueOf(token)).doesNotContain(VALUE).doesNotContain(HASH);
    }

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is not a token")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("FR-ACC-009: a token needs a value")
    void rejectsMissingValue(String value) {
        assertThatThrownBy(() -> PasswordLinkTokenValue.of(value, HASH)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is not a SHA-256 hash")
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
        "gggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggg",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    @DisplayName("FR-ACC-009: the hash is SHA-256 in lower-case hexadecimal")
    void rejectsInvalidHash(String hash) {
        assertThatThrownBy(() -> PasswordLinkTokenValue.of(VALUE, hash)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: the link to create the password carries the token on the public address")
    void buildCreatePasswordLink() {
        PasswordLinkTokenValue token = PasswordLinkTokenValue.of(VALUE, HASH);

        assertThat(token.buildCreatePasswordLink(new PublicUrlValue("https://app.hielosgm.co/")))
                .isEqualTo("https://app.hielosgm.co/auth/create-password?token=" + VALUE);
    }

    @Test
    @DisplayName("FR-ACC-002: the link to reset the password carries the token on the public address")
    void buildResetPasswordLink() {
        PasswordLinkTokenValue token = PasswordLinkTokenValue.of(VALUE, HASH);

        assertThat(token.buildResetPasswordLink(new PublicUrlValue("https://app.hielosgm.co/")))
                .isEqualTo("https://app.hielosgm.co/auth/reset-password?token=" + VALUE);
    }
}
