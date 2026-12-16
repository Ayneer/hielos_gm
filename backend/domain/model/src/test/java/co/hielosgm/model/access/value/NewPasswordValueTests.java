package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.access.exception.PasswordTooWeakException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-002: a password that a user creates has from 8 to 128 characters, with at least one capital
 * letter, one small letter, one digit and one special character.
 */
class NewPasswordValueTests {

    @ParameterizedTest
    @ValueSource(strings = {"Hielo#2026", "Aa1!aaaa", "Ñandú 2026", "Éxito.9z", "  Aa1-  "})
    @DisplayName("FR-ACC-002: a password with capital, small letter, digit and special character is accepted")
    void acceptsStrongPassword(String typed) {
        NewPasswordValue password = NewPasswordValue.of(typed);

        assertThat(password.password().value()).isEqualTo(typed);
    }

    @Test
    @DisplayName("FR-ACC-002: a password has at least 8 characters")
    void minimumLength() {
        assertThat(NewPasswordValue.of("Aa1!aaaa").password().value()).hasSize(8);
        assertThatThrownBy(() -> NewPasswordValue.of("Aa1!aaa"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("8");
    }

    @Test
    @DisplayName("FR-ACC-002: a password has at most 128 characters")
    void maximumLength() {
        String longest = "Aa1!" + "a".repeat(124);

        assertThat(NewPasswordValue.of(longest).password().value()).hasSize(128);
        assertThatThrownBy(() -> NewPasswordValue.of(longest + "a"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("128");
    }

    @Test
    @DisplayName("FR-ACC-002: the length counts characters, not the halves of an emoji")
    void lengthCountsCharacters() {
        String sevenCharacters = "Aa1😀aaa";

        assertThatThrownBy(() -> NewPasswordValue.of(sevenCharacters)).isInstanceOf(PasswordTooWeakException.class);
        assertThat(NewPasswordValue.of(sevenCharacters + "a").password().value()).isEqualTo(sevenCharacters + "a");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("FR-ACC-002: a missing password is a weak password")
    void rejectsMissingPassword(String typed) {
        assertThatThrownBy(() -> NewPasswordValue.of(typed)).isInstanceOf(PasswordTooWeakException.class);
    }

    @Test
    @DisplayName("FR-ACC-002: a password needs a capital letter")
    void needsCapitalLetter() {
        assertThatThrownBy(() -> NewPasswordValue.of("hielo#2026"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("capital");
    }

    @Test
    @DisplayName("FR-ACC-002: a password needs a small letter")
    void needsSmallLetter() {
        assertThatThrownBy(() -> NewPasswordValue.of("HIELO#2026"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("small");
    }

    @Test
    @DisplayName("FR-ACC-002: a password needs a digit")
    void needsDigit() {
        assertThatThrownBy(() -> NewPasswordValue.of("Hielo#Frio"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("digit");
    }

    @Test
    @DisplayName("FR-ACC-002: a password needs a special character; letters with accent are letters")
    void needsSpecialCharacter() {
        assertThatThrownBy(() -> NewPasswordValue.of("Hielo2026"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("special");
        assertThatThrownBy(() -> NewPasswordValue.of("Ñandú2026"))
                .isInstanceOf(PasswordTooWeakException.class).hasMessageContaining("special");
    }

    @Test
    @DisplayName("FR-ACC-002: the error and the text of a new password never show it")
    void neverShowsThePassword() {
        assertThat(NewPasswordValue.of("Hielo#2026").toString()).doesNotContain("Hielo#2026");
        assertThatThrownBy(() -> NewPasswordValue.of("hielo#2026")).message().doesNotContain("hielo#2026");
    }

    @Test
    @DisplayName("FR-ACC-002: a new password wraps a typed password")
    void needsTypedPassword() {
        assertThatThrownBy(() -> new NewPasswordValue(null)).isInstanceOf(IllegalArgumentException.class);
        RawPasswordValue weak = RawPasswordValue.of("abc");
        assertThatThrownBy(() -> new NewPasswordValue(weak)).isInstanceOf(PasswordTooWeakException.class);
    }
}
