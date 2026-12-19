package co.hielosgm.model.catalog.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;
import java.util.UUID;

/**
 * FR-CAT-004: the unit does not exist, was deleted or belongs to another organization; all answer the
 * same, so the answer reveals nothing of other organizations. The API answers it with the code
 * {@link ErrorCode#RESOURCE_NOT_FOUND}.
 */
public class MeasurementUnitNotFoundException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error for the unit that was asked for.
     */
    public MeasurementUnitNotFoundException(UUID unitId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "The unit " + unitId + " does not exist in the organization");
    }
}
