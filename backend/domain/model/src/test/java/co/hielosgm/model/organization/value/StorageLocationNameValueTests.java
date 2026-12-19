package co.hielosgm.model.organization.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.exception.StorageLocationNameInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ORG-002: the name of a storage location is required, without spaces around it, of up to 100
 * characters.
 */
class StorageLocationNameValueTests {

    @Test
    @DisplayName("FR-ORG-002: the name of a storage location is kept without the spaces around it")
    void stripsSpaces() {
        assertThat(new StorageLocationNameValue("  Congelador 1 \t").value()).isEqualTo("Congelador 1");
    }

    @ParameterizedTest(name = "FR-ORG-002: \"{0}\" is not a storage location name")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t \n"})
    @DisplayName("FR-ORG-002: a missing or blank name is rejected")
    void rejectsBlank(String name) {
        assertThatThrownBy(() -> new StorageLocationNameValue(name))
                .isInstanceOf(StorageLocationNameInvalidException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: a name of 100 characters is accepted and one of 101 is rejected")
    void limitsLength() {
        assertThat(new StorageLocationNameValue(" " + "a".repeat(100) + " ").value()).hasSize(100);
        assertThatThrownBy(() -> new StorageLocationNameValue("a".repeat(101)))
                .isInstanceOf(StorageLocationNameInvalidException.class);
    }
}
