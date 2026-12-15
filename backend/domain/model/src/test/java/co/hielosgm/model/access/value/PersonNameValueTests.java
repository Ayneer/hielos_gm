package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009: the name of the administrator is required, without surrounding spaces and with at most
 * 150 characters.
 */
class PersonNameValueTests {

    @Test
    @DisplayName("FR-ACC-009: a name is kept without surrounding spaces")
    void isStripped() {
        PersonNameValue name = new PersonNameValue("  Ana Gómez ");

        assertThat(name.value()).isEqualTo("Ana Gómez");
        assertThat(name).hasToString("Ana Gómez").isEqualTo(new PersonNameValue("Ana Gómez"));
    }

    @Test
    @DisplayName("FR-ACC-009: a name has at most 150 characters")
    void hasMaximumLength() {
        String longest = "a".repeat(PersonNameValue.MAX_LENGTH);

        assertThat(new PersonNameValue(longest).value()).hasSize(150);
        assertThatThrownBy(() -> new PersonNameValue(longest + "a"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is not a name")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("FR-ACC-009: a missing name is rejected")
    void missingNameIsRejected(String text) {
        assertThatThrownBy(() -> new PersonNameValue(text)).isInstanceOf(IllegalArgumentException.class);
    }
}
