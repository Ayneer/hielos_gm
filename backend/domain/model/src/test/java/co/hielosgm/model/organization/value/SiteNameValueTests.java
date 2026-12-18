package co.hielosgm.model.organization.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ORG-003: the name of a site is required, without spaces around it, of up to 100 characters.
 */
class SiteNameValueTests {

    @Test
    @DisplayName("FR-ORG-003: the name of a site is kept without the spaces around it")
    void stripsSpaces() {
        assertThat(new SiteNameValue("  Sede principal \t").value()).isEqualTo("Sede principal");
    }

    @ParameterizedTest(name = "FR-ORG-003: \"{0}\" is not a site name")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t \n"})
    @DisplayName("FR-ORG-003: a missing or blank name is rejected")
    void rejectsBlank(String name) {
        assertThatThrownBy(() -> new SiteNameValue(name)).isInstanceOf(SiteNameInvalidException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: the name has up to 100 characters, counted after removing the spaces around it")
    void limitsLength() {
        assertThat(new SiteNameValue(" " + "a".repeat(100) + " ").value()).hasSize(100);
        assertThatThrownBy(() -> new SiteNameValue("a".repeat(101))).isInstanceOf(SiteNameInvalidException.class);
    }

    @Test
    @DisplayName("FR-ORG-003: two names are the same name without regard to capital letters")
    void comparesWithoutCase() {
        assertThat(new SiteNameValue("Sede Norte").sameAs(new SiteNameValue("sede norte"))).isTrue();
        assertThat(new SiteNameValue("Sede Norte").sameAs(new SiteNameValue("Sede Sur"))).isFalse();
    }
}
