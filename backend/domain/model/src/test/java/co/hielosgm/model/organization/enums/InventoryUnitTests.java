package co.hielosgm.model.organization.enums;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ORG-002: the unit of a storage location is chosen when it is created, among the allowed ones.
 */
class InventoryUnitTests {

    @Test
    @DisplayName("FR-ORG-002: kg is the only unit of Hielos G&M today, and it is read by its code")
    void kgIsAllowed() {
        assertThat(InventoryUnit.values()).containsExactly(InventoryUnit.KG);
        assertThat(InventoryUnit.parse("KG")).isEqualTo(InventoryUnit.KG);
    }

    @ParameterizedTest(name = "FR-ORG-002: the unit {0} is not valid")
    @NullSource
    @ValueSource(strings = {"", " ", "kg", " KG", "LB", "UNIT"})
    @DisplayName("FR-ORG-002: a missing unit or one that is not allowed is STORAGE_UNIT_INVALID")
    void otherUnitsAreInvalid(String code) {
        assertThatThrownBy(() -> InventoryUnit.parse(code)).isInstanceOf(StorageUnitInvalidException.class);
    }
}
