package co.hielosgm.model.catalog.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-CAT-004: a measurement unit belongs to one organization, with its name, symbol and state.
 */
class MeasurementUnitTests {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final MeasurementUnitNameValue NAME = new MeasurementUnitNameValue("Kilogramo");
    private static final MeasurementUnitSymbolValue SYMBOL = new MeasurementUnitSymbolValue("kg");

    @Test
    @DisplayName("FR-CAT-004: a new unit is of its organization, active, in version 0, without id")
    void newUnit() {
        MeasurementUnit unit = MeasurementUnit.create(ORGANIZATION, NAME, SYMBOL);

        assertThat(unit).isEqualTo(new MeasurementUnit(null, ORGANIZATION, NAME, SYMBOL,
                MeasurementUnitStatus.ACTIVE, 0));
        assertThat(unit.isActive()).isTrue();
    }

    @Test
    @DisplayName("FR-CAT-004: an edited unit keeps its organization and takes the version that was read")
    void change() {
        MeasurementUnit unit = new MeasurementUnit(ID, ORGANIZATION, NAME, SYMBOL, MeasurementUnitStatus.ACTIVE, 4);
        MeasurementUnitNameValue newName = new MeasurementUnitNameValue("Libra");
        MeasurementUnitSymbolValue newSymbol = new MeasurementUnitSymbolValue("lb");

        MeasurementUnit changed = unit.change(newName, newSymbol, MeasurementUnitStatus.INACTIVE, 3);

        assertThat(changed).isEqualTo(new MeasurementUnit(ID, ORGANIZATION, newName, newSymbol,
                MeasurementUnitStatus.INACTIVE, 3));
        assertThat(changed.isActive()).isFalse();
        assertThat(unit.sameData(NAME, SYMBOL, MeasurementUnitStatus.ACTIVE)).isTrue();
        assertThat(unit.sameData(newName, SYMBOL, MeasurementUnitStatus.ACTIVE)).isFalse();
        assertThat(unit.sameData(NAME, newSymbol, MeasurementUnitStatus.ACTIVE)).isFalse();
        assertThat(unit.sameData(NAME, SYMBOL, MeasurementUnitStatus.INACTIVE)).isFalse();
    }

    @Test
    @DisplayName("FR-CAT-004: a unit needs its organization, its name, its symbol and its state")
    void rejectsIncomplete() {
        assertThatThrownBy(() -> new MeasurementUnit(ID, null, NAME, SYMBOL, MeasurementUnitStatus.ACTIVE, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MeasurementUnit(ID, ORGANIZATION, null, SYMBOL, MeasurementUnitStatus.ACTIVE,
                0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MeasurementUnit(ID, ORGANIZATION, NAME, null, MeasurementUnitStatus.ACTIVE,
                0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MeasurementUnit(ID, ORGANIZATION, NAME, SYMBOL, null, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MeasurementUnit(ID, ORGANIZATION, NAME, SYMBOL, MeasurementUnitStatus.ACTIVE,
                -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
