package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009: the email address of the administrator is required, valid and normalized.
 */
class EmailAddressValueTests {

    @Test
    @DisplayName("FR-ACC-009: an address is kept without spaces and in lower case")
    void isNormalized() {
        EmailAddressValue address = new EmailAddressValue("  Admin@HielosGM.co ");

        assertThat(address.value()).isEqualTo("admin@hielosgm.co");
        assertThat(address).hasToString("admin@hielosgm.co").isEqualTo(new EmailAddressValue("admin@hielosgm.co"));
    }

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is not an address")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "admin", "admin@", "@hielosgm.co", "admin@hielosgm", "ad min@hielosgm.co",
        "admin@@hielosgm.co", "admin@hielosgm..co", "admin@.co"})
    @DisplayName("FR-ACC-009: a missing or malformed address is rejected")
    void rejectsMalformedAddress(String value) {
        assertThatThrownBy(() -> new EmailAddressValue(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-ACC-009: an address has at most 254 characters")
    void rejectsTooLongAddress() {
        String domain = "@hielosgm.co";
        String longest = "a".repeat(EmailAddressValue.MAX_LENGTH - domain.length()) + domain;

        assertThat(new EmailAddressValue(longest).value()).hasSize(EmailAddressValue.MAX_LENGTH);
        assertThatThrownBy(() -> new EmailAddressValue("a" + longest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("254");
    }
}
