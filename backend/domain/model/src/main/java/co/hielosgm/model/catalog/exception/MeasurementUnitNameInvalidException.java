package co.hielosgm.model.catalog.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-CAT-004: the name of the unit is missing, blank or longer than 50 characters. The API answers it
 * with the code {@link ErrorCode#MEASUREMENT_UNIT_NAME_INVALID}.
 */
public class MeasurementUnitNameInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public MeasurementUnitNameInvalidException() {
        super(ErrorCode.MEASUREMENT_UNIT_NAME_INVALID, "The unit name is empty or longer than 50 characters");
    }
}
