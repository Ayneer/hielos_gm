package co.hielosgm.model.catalog.exception;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * FR-CAT-004: the rules of the measurement units that the user can break carry their own stable codes.
 */
class MeasurementUnitExceptionsTests {

    @Test
    @DisplayName("FR-CAT-004: an empty or too long unit name carries its own code")
    void invalidName() {
        BusinessRuleException error = new MeasurementUnitNameInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.MEASUREMENT_UNIT_NAME_INVALID);
        assertThat(error).hasMessage("The unit name is empty or longer than 50 characters");
    }

    @Test
    @DisplayName("FR-CAT-004: an empty or too long unit symbol carries its own code")
    void invalidSymbol() {
        BusinessRuleException error = new MeasurementUnitSymbolInvalidException();

        assertThat(error.code()).isEqualTo(ErrorCode.MEASUREMENT_UNIT_SYMBOL_INVALID);
        assertThat(error).hasMessage("The unit symbol is empty or longer than 10 characters");
    }

    @Test
    @DisplayName("FR-CAT-004: a repeated name or symbol carries its own code")
    void taken() {
        BusinessRuleException name = new MeasurementUnitNameTakenException();
        BusinessRuleException symbol = new MeasurementUnitSymbolTakenException();

        assertThat(name.code()).isEqualTo(ErrorCode.MEASUREMENT_UNIT_NAME_TAKEN);
        assertThat(name).hasMessage("Another unit of the organization has this name");
        assertThat(symbol.code()).isEqualTo(ErrorCode.MEASUREMENT_UNIT_SYMBOL_TAKEN);
        assertThat(symbol).hasMessage("Another unit of the organization has this symbol");
    }

    @Test
    @DisplayName("FR-CAT-004: a unit of another organization is not found, and one in use is not deleted")
    void notFoundAndInUse() {
        UUID unit = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
        BusinessRuleException notFound = new MeasurementUnitNotFoundException(unit);
        BusinessRuleException inUse = new MeasurementUnitInUseException(unit);

        assertThat(notFound.code()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        assertThat(notFound).hasMessage("The unit " + unit + " does not exist in the organization");
        assertThat(inUse.code()).isEqualTo(ErrorCode.MEASUREMENT_UNIT_IN_USE);
        assertThat(inUse).hasMessage("The unit " + unit + " is used and cannot be deleted");
    }
}
