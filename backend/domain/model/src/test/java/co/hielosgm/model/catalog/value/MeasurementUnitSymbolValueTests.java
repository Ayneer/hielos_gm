package co.hielosgm.model.catalog.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-CAT-004: the symbol of a measurement unit is required, without spaces around it, of up to 10
 * characters.
 */
class MeasurementUnitSymbolValueTests {

    @Test
    @DisplayName("FR-CAT-004: the symbol of a unit is kept without the spaces around it, in its own case")
    void stripsSpaces() {
        assertThat(new MeasurementUnitSymbolValue(" kg ").value()).isEqualTo("kg");
    }

    @ParameterizedTest(name = "FR-CAT-004: \"{0}\" is not a unit symbol")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t \n"})
    @DisplayName("FR-CAT-004: a missing or blank symbol is rejected")
    void rejectsBlank(String symbol) {
        assertThatThrownBy(() -> new MeasurementUnitSymbolValue(symbol))
                .isInstanceOf(MeasurementUnitSymbolInvalidException.class);
    }

    @Test
    @DisplayName("FR-CAT-004: the symbol has up to 10 characters, counted after removing the spaces around it")
    void limitsLength() {
        assertThat(new MeasurementUnitSymbolValue(" " + "b".repeat(10) + " ").value()).hasSize(10);
        assertThatThrownBy(() -> new MeasurementUnitSymbolValue("b".repeat(11)))
                .isInstanceOf(MeasurementUnitSymbolInvalidException.class);
    }
}
