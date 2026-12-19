package co.hielosgm.model.organization.exception;

import co.hielosgm.model.shared.enums.ErrorCode;
import co.hielosgm.model.shared.exception.BusinessRuleException;

/**
 * FR-ORG-002: the name of the storage location is empty or longer than
 * {@link co.hielosgm.model.organization.value.StorageLocationNameValue#MAX_LENGTH} characters. The API
 * answers it with the code {@link ErrorCode#STORAGE_LOCATION_NAME_INVALID}.
 */
public class StorageLocationNameInvalidException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     */
    public StorageLocationNameInvalidException() {
        super(ErrorCode.STORAGE_LOCATION_NAME_INVALID,
                "The storage location name is empty or longer than 100 characters");
    }
}
