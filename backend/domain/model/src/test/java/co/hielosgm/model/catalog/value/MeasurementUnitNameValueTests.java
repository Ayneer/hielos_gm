package co.hielosgm.model.catalog.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.exception.MeasurementUnitNameInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-CAT-004: the name of a measurement unit is required, without spaces around it, of up to 50
 * characters.
 */
class MeasurementUnitNameValueTests {

    @Test
    @DisplayName("FR-CAT-004: the name of a unit is kept without the spaces around it")
    void stripsSpaces() {
        assertThat(new MeasurementUnitNameValue("  Kilogramo \t").value()).isEqualTo("Kilogramo");
    }

    @ParameterizedTest(name = "FR-CAT-004: \"{0}\" is not a unit name")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t \n"})
    @DisplayName("FR-CAT-004: a missing or blank name is rejected")
    void rejectsBlank(String name) {
        assertThatThrownBy(() -> new MeasurementUnitNameValue(name))
                .isInstanceOf(MeasurementUnitNameInvalidException.class);
    }

    @Test
    @DisplayName("FR-CAT-004: the name has up to 50 characters, counted after removing the spaces around it")
    void limitsLength() {
        assertThat(new MeasurementUnitNameValue(" " + "a".repeat(50) + " ").value()).hasSize(50);
        assertThatThrownBy(() -> new MeasurementUnitNameValue("a".repeat(51)))
                .isInstanceOf(MeasurementUnitNameInvalidException.class);
    }
}
