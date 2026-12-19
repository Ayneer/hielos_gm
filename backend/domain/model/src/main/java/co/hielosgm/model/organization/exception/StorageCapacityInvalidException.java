package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ORG-002: the capacity of the storage location is missing, not greater than zero, has more than 3
 * decimals or is too large. The API answers it with the code {@link ErrorCode#STORAGE_CAPACITY_INVALID}.
 */
public class StorageCapacityInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public StorageCapacityInvalidException() {
        super(ErrorCode.STORAGE_CAPACITY_INVALID,
                "The capacity is missing, not greater than zero, with more than 3 decimals or too large");
    }
}
