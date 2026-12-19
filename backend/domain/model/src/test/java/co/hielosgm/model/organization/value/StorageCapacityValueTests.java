package co.hielosgm.model.organization.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.exception.StorageCapacityInvalidException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ORG-002: the capacity of a storage location, in its unit, is greater than zero, with up to 3
 * decimals and up to 999999999.999.
 */
class StorageCapacityValueTests {

    @Test
    @DisplayName("FR-ORG-002: a capacity is kept with 3 decimals")
    void keepsThreeDecimals() {
        assertThat(StorageCapacityValue.parse("204").value()).isEqualByComparingTo("204").hasToString("204.000");
        assertThat(StorageCapacityValue.parse("0.001").value()).hasToString("0.001");
        assertThat(StorageCapacityValue.parse("204.50").value()).hasToString("204.500");
        assertThat(StorageCapacityValue.parse("999999999.999").value()).hasToString("999999999.999");
        assertThat(new StorageCapacityValue(new BigDecimal("12.5000")).value()).hasToString("12.500");
    }

    @ParameterizedTest(name = "FR-ORG-002: \"{0}\" is not a capacity")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "0", "0.000", "-1", "1.0001", "1000000000", "abc", "1e3", "12,5", " 12"})
    @DisplayName("FR-ORG-002: a missing, zero, negative, too precise, too large or malformed capacity is rejected")
    void rejectsInvalid(String capacity) {
        assertThatThrownBy(() -> StorageCapacityValue.parse(capacity))
                .isInstanceOf(StorageCapacityInvalidException.class);
    }

    @Test
    @DisplayName("FR-ORG-002: a capacity needs its value")
    void needsValue() {
        assertThatThrownBy(() -> new StorageCapacityValue(null))
                .isInstanceOf(StorageCapacityInvalidException.class);
    }
}
