package co.hielosgm.model.catalog.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;

/**
 * FR-CAT-004: a record uses the unit, so it is not deleted; it can be disabled instead. The API
 * answers it with the code {@link ErrorCode#MEASUREMENT_UNIT_IN_USE}.
 */
public class MeasurementUnitInUseException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the unit that was asked to delete.
     */
    public MeasurementUnitInUseException(UUID unitId) {
        super(ErrorCode.MEASUREMENT_UNIT_IN_USE, "The unit " + unitId + " is used and cannot be deleted");
    }
}
