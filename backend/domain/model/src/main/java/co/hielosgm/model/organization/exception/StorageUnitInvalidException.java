package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ORG-002, FR-CAT-004: the unit of the storage location is missing, is not a measurement unit of the
 * organization or is disabled. The API answers it with the code {@link ErrorCode#STORAGE_UNIT_INVALID}.
 */
public class StorageUnitInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public StorageUnitInvalidException() {
        super(ErrorCode.STORAGE_UNIT_INVALID,
                "The unit of the storage location is missing, not of the organization or disabled");
    }
}
