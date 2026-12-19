package co.hielosgm.model.catalog.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-CAT-004: another unit of the organization already has the symbol, without regard to capital
 * letters. The API answers it with the code {@link ErrorCode#MEASUREMENT_UNIT_SYMBOL_TAKEN}.
 */
public class MeasurementUnitSymbolTakenException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public MeasurementUnitSymbolTakenException() {
        super(ErrorCode.MEASUREMENT_UNIT_SYMBOL_TAKEN, "Another unit of the organization has this symbol");
    }
}
