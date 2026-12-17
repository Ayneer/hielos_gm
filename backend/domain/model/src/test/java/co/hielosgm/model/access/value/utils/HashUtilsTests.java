package co.hielosgm.model.access.value.utils;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009, FR-ACC-001: the tokens of the password links and of the sessions are stored only as a
 * SHA-256 hash in lower-case hexadecimal, and this check recognizes one.
 */
class HashUtilsTests {

    @Test
    @DisplayName("FR-ACC-009, FR-ACC-001: 64 lower-case hexadecimal characters are a SHA-256 hash")
    void recognizesSha256Hash() {
        assertThat(HashUtils.isSha256Hex("0123456789abcdef".repeat(4))).isTrue();
        assertThat(HashUtils.SHA_256_HEX_LENGTH).isEqualTo(64);
    }

    @ParameterizedTest(name = "FR-ACC-009, FR-ACC-001: \"{0}\" is not a SHA-256 hash")
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
        "gggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggg",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    @DisplayName("FR-ACC-009, FR-ACC-001: no text, another length, capital letters or non-hexadecimal text are not")
    void rejectsWhatIsNotAHash(String text) {
        assertThat(HashUtils.isSha256Hex(text)).isFalse();
    }
}
