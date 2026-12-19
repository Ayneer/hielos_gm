package co.hielosgm.model.catalog.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-CAT-004: the symbol of the unit is missing, blank or longer than 10 characters. The API answers
 * it with the code {@link ErrorCode#MEASUREMENT_UNIT_SYMBOL_INVALID}.
 */
public class MeasurementUnitSymbolInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public MeasurementUnitSymbolInvalidException() {
        super(ErrorCode.MEASUREMENT_UNIT_SYMBOL_INVALID, "The unit symbol is empty or longer than 10 characters");
    }
}
